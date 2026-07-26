# agent/graph.py
#
# This file defines the LangGraph AI workflow for job description analysis.
#
# WHAT IS LANGGRAPH?
#   LangGraph lets you build AI workflows as a "state machine" —
#   a graph where:
#     - NODES = processing steps (each one does something with the data)
#     - EDGES = connections between steps (defines the flow)
#     - STATE = the shared data that flows through every node
#
#   Imagine an assembly line: the job description goes in at one end,
#   passes through AI processing steps, and a structured analysis comes out.
#
# OUR WORKFLOW (MVP — 2 nodes):
#
#   START
#     ↓
#   [analyze_job_node]  ← Sends job description to Gemini, gets raw analysis
#     ↓
#   [parse_output_node] ← Parses the raw text into a Python dict (JSON)
#     ↓
#   END

import json
import os
import logging
from typing import TypedDict

from dotenv import load_dotenv
from langchain_groq import ChatGroq
from langchain_core.messages import HumanMessage, SystemMessage
from langgraph.graph import StateGraph, START, END

from agent.prompts import SYSTEM_PROMPT, JOB_ANALYSIS_PROMPT

# Load environment variables from the .env file
# This makes GEMINI_API_KEY available via os.getenv()
# Must be called before creating the LLM client below
load_dotenv()

# Set up logging — same pattern as in our Java service
# Shows debug info in the console while developing
logger = logging.getLogger(__name__)


# =============================================================================
# STATE DEFINITION
# =============================================================================
# TypedDict defines the "shape" of data that flows through our graph.
# Every node receives this state and returns a partial update to it.
#
# Think of State as a shared clipboard that all nodes can read and write.
# This is how nodes communicate — not directly with each other,
# but through shared state. Clean and decoupled.

class JobAnalysisState(TypedDict):
    """
    The state object that flows through every node in our graph.

    Fields:
        job_description: The raw job posting text the user wants analyzed.
        raw_response:    The raw text response from Gemini (before parsing).
        analysis:        The final parsed result as a Python dictionary.
        error:           Error message if something goes wrong (None = success).
    """
    job_description: str   # Input: the job description to analyze
    raw_response: str      # Intermediate: Gemini's raw text output
    analysis: dict         # Output: parsed JSON as a Python dict
    error: str             # Error message if something failed


# =============================================================================
# LLM CLIENT SETUP
# =============================================================================
# Create the Gemini client. This object is what we call to send prompts
# to the AI model and get responses back.
#
# ChatGoogleGenerativeAI is LangChain's wrapper around Google's Gemini API.
# It handles:
#   - Authentication (using our API key from .env)
#   - Sending HTTP requests to Google's servers
#   - Parsing the response back into LangChain message objects

def _create_llm():
    """
    Factory function to create the Groq LLM client.

    Why a function and not just a module-level variable?
    - It's easier to test (you can mock this function)
    - The error message is clearer if the API key is missing
    - Follows the same Factory pattern as our Java ApiResponse class

    Returns:
        ChatGroq: The configured Groq LLM client.
    """
    api_key = os.getenv("GROQ_API_KEY")
    model_name = os.getenv("GROQ_MODEL", "llama-3.1-8b-instant")  # Extremely fast, free Llama 3 model

    if not api_key or api_key == "your_groq_api_key_here":
        raise ValueError(
            "GROQ_API_KEY is not set in your .env file! "
            "Get a free key at: https://console.groq.com"
        )

    return ChatGroq(
        model=model_name,
        api_key=api_key,
        temperature=0.3,    # Lower = more consistent/predictable output
                            # 0.0 = deterministic, 1.0 = very creative/random
                            # 0.3 is a good balance for structured analysis
    )


# =============================================================================
# NODE FUNCTIONS
# =============================================================================
# Each node is just a Python function that:
#   - Takes the current state as input
#   - Does some work (calls Gemini, parses JSON, etc.)
#   - Returns a dict with the fields it wants to UPDATE in the state
#
# Note: return value is MERGED into state, not a complete replacement.
# So returning {"raw_response": "..."} only updates that one field.

def analyze_job_node(state: JobAnalysisState) -> dict:
    """
    NODE 1: Sends the job description to Gemini and gets a raw analysis.

    This is where the actual AI magic happens. We:
    1. Build the prompt using our template from prompts.py
    2. Send it to Gemini via LangChain
    3. Store the raw text response in state for the next node to parse

    Args:
        state: The current graph state containing the job_description.

    Returns:
        dict: Updates to apply to state — either raw_response or error.
    """
    logger.info("NODE: analyze_job_node — calling Gemini API")

    try:
        llm = _create_llm()

        # Format our prompt template with the actual job description
        # The {job_description} placeholder in the template gets replaced here
        user_prompt = JOB_ANALYSIS_PROMPT.format(
            job_description=state["job_description"]
        )

        # Build the message list — LangChain uses a conversation format:
        #   SystemMessage = background instructions ("You are a career advisor...")
        #   HumanMessage  = the actual request ("Analyze this job description...")
        messages = [
            SystemMessage(content=SYSTEM_PROMPT),
            HumanMessage(content=user_prompt)
        ]

        # Call Gemini! This is the actual HTTP request to Google's API.
        # .invoke() sends the messages and waits for the full response.
        response = llm.invoke(messages)

        # response.content is the text the AI returned
        raw_text = response.content
        logger.info("NODE: analyze_job_node — Gemini responded successfully")
        logger.debug("Raw response: %s", raw_text[:200])  # log first 200 chars only

        # Return the update — only this field changes in state
        return {"raw_response": raw_text, "error": None}

    except Exception as e:
        logger.error("NODE: analyze_job_node — Error calling Gemini: %s", str(e))
        return {"error": str(e), "raw_response": ""}


def parse_output_node(state: JobAnalysisState) -> dict:
    """
    NODE 2: Parses Gemini's raw text response into a Python dictionary.

    Gemini returns a string that looks like JSON. We need to:
    1. Clean up any extra text (sometimes AI adds ```json ``` code fences)
    2. Parse it with json.loads() to get a real Python dict
    3. If parsing fails, return a structured error instead of crashing

    Args:
        state: The current state containing raw_response from Node 1.

    Returns:
        dict: Updates to state — either the parsed analysis dict or an error.
    """
    logger.info("NODE: parse_output_node — parsing Gemini response")

    # If the previous node had an error, skip parsing and propagate the error
    if state.get("error"):
        return {"analysis": {}, "error": state["error"]}

    raw_text = state["raw_response"]

    try:
        # Clean up common AI response artifacts:
        # Sometimes Gemini wraps JSON in ```json ... ``` markdown code fences
        cleaned = raw_text.strip()

        if cleaned.startswith("```json"):
            # Remove ```json at the start and ``` at the end
            cleaned = cleaned[7:]  # remove "```json"
            cleaned = cleaned.rstrip("`").strip()
        elif cleaned.startswith("```"):
            cleaned = cleaned[3:]
            cleaned = cleaned.rstrip("`").strip()

        # Parse the cleaned string as JSON
        # json.loads() converts a JSON string into a Python dictionary
        analysis_dict = json.loads(cleaned)

        logger.info("NODE: parse_output_node — JSON parsed successfully")
        return {"analysis": analysis_dict, "error": None}

    except json.JSONDecodeError as e:
        # If Gemini returned something that isn't valid JSON
        logger.error("NODE: parse_output_node — JSON parse failed: %s", str(e))
        logger.error("Raw text was: %s", raw_text[:500])

        # Return a fallback structure so the API always returns something useful
        return {
            "analysis": {
                "error": "AI response could not be parsed as JSON",
                "raw_response": raw_text,
                "recommended_action": "Please try again"
            },
            "error": f"JSON parse error: {str(e)}"
        }


# =============================================================================
# GRAPH BUILDER
# =============================================================================
# This is where we wire the nodes together into a workflow.
# Think of it like drawing arrows on a flowchart.

def build_job_analysis_graph():
    """
    Builds and compiles the LangGraph workflow for job analysis.

    DESIGN PATTERN — Builder Pattern:
      This function constructs the graph step by step, then "compiles" it
      into a runnable object. Separating construction from usage makes
      the graph easy to modify (add nodes, change edges) without touching
      the calling code.

    The graph flow:
      START → analyze_job_node → parse_output_node → END

    Returns:
        CompiledStateGraph: A runnable graph you can call with .invoke()
    """
    # Create a new StateGraph that uses our JobAnalysisState schema
    # This tells LangGraph what fields the state has
    graph = StateGraph(JobAnalysisState)

    # ADD NODES — register our processing functions
    # First arg: the node's name (used when adding edges)
    # Second arg: the function to call when this node runs
    graph.add_node("analyze_job", analyze_job_node)
    graph.add_node("parse_output", parse_output_node)

    # ADD EDGES — define the flow between nodes
    # START is a special LangGraph constant meaning "the beginning"
    # END is a special LangGraph constant meaning "we're done"
    graph.add_edge(START, "analyze_job")          # Start → analyze
    graph.add_edge("analyze_job", "parse_output") # analyze → parse
    graph.add_edge("parse_output", END)           # parse → End

    # COMPILE — validates the graph and returns a runnable object
    # After compiling, call compiled_graph.invoke(initial_state) to run it
    compiled = graph.compile()
    logger.info("LangGraph job analysis workflow compiled successfully")
    return compiled


# =============================================================================
# CONVENIENCE FUNCTION
# =============================================================================

def analyze_job_description(job_description: str) -> dict:
    """
    Main entry point for analyzing a job description.

    This is what main.py (FastAPI) will call. It:
    1. Builds the graph
    2. Runs it with the job description as input
    3. Returns the final analysis dict

    Args:
        job_description: The raw text of the job posting to analyze.

    Returns:
        dict: The analysis result with keys like 'required_skills',
              'application_tips', 'recommended_action', etc.
    """
    logger.info("Starting job analysis for description of length: %d", len(job_description))

    # Build the graph
    graph = build_job_analysis_graph()

    # Define the initial state — only job_description is set at the start.
    # The other fields will be filled in as nodes run.
    initial_state: JobAnalysisState = {
        "job_description": job_description,
        "raw_response": "",
        "analysis": {},
        "error": None
    }

    # Run the graph — this executes all nodes in sequence
    final_state = graph.invoke(initial_state)

    logger.info("Job analysis complete. Error: %s", final_state.get("error"))

    # Return the final result
    return {
        "analysis": final_state.get("analysis", {}),
        "error": final_state.get("error")
    }
