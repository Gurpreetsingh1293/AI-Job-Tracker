# agent/prompts.py
#
# This file contains all the prompt templates for our AI agent.
#
# WHAT IS A PROMPT?
#   A prompt is the instruction/message we send to the AI model (Gemini).
#   The quality of the prompt directly determines the quality of the AI's output.
#   This is called "Prompt Engineering" — writing clear, structured instructions
#   so the AI gives consistent, useful responses.
#
# WHY A SEPARATE FILE?
#   Single Responsibility Principle — prompt text is its own concern.
#   If we want to improve the AI's output, we only edit this file.
#   The graph logic (graph.py) doesn't need to change at all.

# =============================================================================
# SYSTEM PROMPT
# =============================================================================
# The "system" message sets the AI's role and behavior for the entire session.
# Think of it as a job description for the AI — you're telling it WHO to be.

SYSTEM_PROMPT = """You are an expert career advisor and job application analyst 
with 15+ years of experience helping software engineers and developers land jobs 
at top tech companies.

Your role is to analyze job descriptions and provide actionable, honest insights 
to help the candidate decide whether to apply and how to prepare.

Always respond with valid JSON only. No markdown, no explanation outside the JSON.
"""

# =============================================================================
# JOB ANALYSIS PROMPT
# =============================================================================
# This is the main prompt that asks Gemini to analyze a job description.
#
# Key prompt engineering techniques used here:
#   1. ROLE — Tell the AI who it is (done in SYSTEM_PROMPT above)
#   2. TASK — Be specific about exactly what to do
#   3. FORMAT — Provide the exact output format you want
#   4. CONSTRAINTS — Tell it what NOT to do (no markdown, only JSON)
#
# The {job_description} part is a placeholder — Python's .format() method
# replaces it with the actual job description text at runtime.

JOB_ANALYSIS_PROMPT = """Analyze the following job description and return a JSON object 
with exactly this structure (no other text, just the JSON):

{{
    "job_summary": "2-3 sentence summary of what this role involves",
    "required_skills": ["skill1", "skill2", "skill3"],
    "nice_to_have_skills": ["skill1", "skill2"],
    "experience_level": "Junior | Mid-Level | Senior | Staff | Not specified",
    "key_responsibilities": ["responsibility1", "responsibility2", "responsibility3"],
    "company_culture_hints": "Brief insight about company culture based on the description",
    "application_tips": [
        "Specific tip 1 for applying to this role",
        "Specific tip 2",
        "Specific tip 3"
    ],
    "red_flags": ["Any concerns or red flags in the job description, empty list if none"],
    "match_difficulty": "Easy | Moderate | Challenging | Very Challenging",
    "match_difficulty_reason": "One sentence explaining why you rated the difficulty this way",
    "recommended_action": "Apply Now | Apply with Preparation | Research More | Skip"
}}

Job Description to analyze:
---
{job_description}
---

Remember: Return ONLY the JSON object. No other text before or after it."""


# =============================================================================
# QUICK TIPS PROMPT (for shorter job descriptions or re-analysis)
# =============================================================================
# A lighter-weight prompt for when we just want quick bullet points.
# We'll use this in a later phase for a "quick scan" feature.

QUICK_TIPS_PROMPT = """Given this job description, give 3 quick tips for the applicant.
Return as JSON: {{"tips": ["tip1", "tip2", "tip3"]}}

Job description: {job_description}"""
