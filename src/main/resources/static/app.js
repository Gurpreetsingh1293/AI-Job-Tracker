/**
 * app.js — The Frontend Logic
 * 
 * This file handles all the interactivity of our web app:
 * 1. Fetching data from our Spring Boot API
 * 2. Updating the HTML (DOM Manipulation)
 * 3. Handling button clicks and form submissions
 */

const API_BASE_URL = 'http://localhost:8080/api/jobs';

// DOM Elements — Getting references to the HTML elements we need to change
const jobsTableBody = document.getElementById('jobsTableBody');
const totalJobsEl = document.getElementById('totalJobs');
const appliedJobsEl = document.getElementById('appliedJobs');
const interviewJobsEl = document.getElementById('interviewJobs');

const jobModal = document.getElementById('jobModal');
const jobForm = document.getElementById('jobForm');
const jobDescriptionInput = document.getElementById('jobDescription');
const analyzeBtn = document.getElementById('analyzeBtn');

// AI Panel Elements
const aiPlaceholder = document.getElementById('aiPlaceholder');
const aiContent = document.getElementById('aiContent');
const aiAction = document.getElementById('aiAction');
const aiRequiredSkills = document.getElementById('aiRequiredSkills');
const aiTips = document.getElementById('aiTips');
const aiRedFlags = document.getElementById('aiRedFlags');
const aiRedFlagsSection = document.getElementById('aiRedFlagsSection');
const aiDifficultyBadge = document.getElementById('aiDifficultyBadge');

let currentJobs = []; // Store the jobs we fetch from the server

// ==========================================================================
// Initialization
// ==========================================================================
document.addEventListener('DOMContentLoaded', () => {
    fetchJobs(); // Load jobs when the page loads

    // Listen for text input in the Job Description box
    // Enable the "Save & Analyze" button only if there is text
    jobDescriptionInput.addEventListener('input', (e) => {
        analyzeBtn.disabled = e.target.value.trim().length === 0;
    });
});

// ==========================================================================
// API Calls (Talking to Spring Boot)
// ==========================================================================

/**
 * Fetches all jobs from the backend via GET /api/jobs
 */
async function fetchJobs() {
    try {
        const response = await fetch(API_BASE_URL);
        const json = await response.json();
        
        if (json.success) {
            currentJobs = json.data;
            renderJobsTable(currentJobs);
            updateStats(currentJobs);
        } else {
            showToast('Failed to load jobs', 'error');
        }
    } catch (error) {
        console.error('Error fetching jobs:', error);
        showToast('Server connection error. Is Spring Boot running?', 'error');
    }
}

/**
 * Creates a new job via POST /api/jobs
 */
async function createJob(jobData) {
    try {
        const response = await fetch(API_BASE_URL, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(jobData)
        });
        const json = await response.json();
        return json;
    } catch (error) {
        console.error('Error creating job:', error);
        throw error;
    }
}

/**
 * Triggers the AI Analysis via POST /api/jobs/{id}/analyze
 */
async function triggerAiAnalysis(jobId, description) {
    showToast('Sending to Gemini AI... Please wait ⏳', 'info');
    
    try {
        const response = await fetch(`${API_BASE_URL}/${jobId}/analyze`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ jobDescription: description })
        });
        
        const json = await response.json();
        if (json.success) {
            showToast('AI Analysis Complete! 🎉', 'success');
            // Refresh the jobs list to get the new analysis data
            await fetchJobs();
            // Display the analysis
            displayAiAnalysis(json.data.aiAnalysis);
        } else {
            showToast(`AI Error: ${json.message}`, 'error');
        }
    } catch (error) {
        console.error('Error triggering AI:', error);
        showToast('Failed to connect to the AI Agent.', 'error');
    }
}

// ==========================================================================
// UI Rendering
// ==========================================================================

function renderJobsTable(jobs) {
    jobsTableBody.innerHTML = ''; // Clear existing rows

    if (jobs.length === 0) {
        jobsTableBody.innerHTML = '<tr><td colspan="5" style="text-align: center; padding: 2rem;">No jobs added yet. Click "Add New Job" to start!</td></tr>';
        return;
    }

    jobs.forEach(job => {
        // Create a new <tr> element for each job
        const tr = document.createElement('tr');
        
        // When a row is clicked, show its AI analysis (if it has one)
        tr.onclick = () => handleRowClick(job);

        // Format the date nicely
        const date = new Date(job.createdAt).toLocaleDateString();

        tr.innerHTML = `
            <td>
                <div class="job-company">${job.companyName}</div>
                ${job.aiAnalysis ? '<i class="fa-solid fa-sparkles text-purple" title="Has AI Analysis"></i>' : ''}
            </td>
            <td class="job-title">${job.jobTitle}</td>
            <td><span class="badge status-${job.status}">${job.status}</span></td>
            <td>${date}</td>
            <td>
                <button class="btn-icon delete" onclick="deleteJob(event, ${job.id})">
                    <i class="fa-solid fa-trash"></i>
                </button>
            </td>
        `;
        jobsTableBody.appendChild(tr);
    });
}

function updateStats(jobs) {
    totalJobsEl.innerText = jobs.length;
    
    const applied = jobs.filter(j => j.status === 'Applied').length;
    appliedJobsEl.innerText = applied;

    const interviewing = jobs.filter(j => j.status === 'Interviewing').length;
    interviewJobsEl.innerText = interviewing;
}

function handleRowClick(job) {
    if (job.aiAnalysis) {
        displayAiAnalysis(job.aiAnalysis);
    } else {
        aiPlaceholder.classList.remove('hidden');
        aiContent.classList.add('hidden');
        aiPlaceholder.innerHTML = `
            <i class="fa-solid fa-folder-open"></i>
            <h3>No Analysis Found</h3>
            <p>You didn't analyze a job description for ${job.companyName}.</p>
        `;
    }
}

/**
 * Parses the JSON string from the database and updates the AI Panel UI
 */
function displayAiAnalysis(aiAnalysisString) {
    if (!aiAnalysisString) return;

    try {
        // aiAnalysisString is the FULL JSON response from FastAPI
        const apiResponse = JSON.parse(aiAnalysisString);
        
        // Hide placeholder, show content
        aiPlaceholder.classList.add('hidden');
        aiContent.classList.remove('hidden');

        // Check if the AI encountered an error (like Quota Exceeded)
        if (apiResponse.success === false) {
            aiAction.innerText = "Error";
            aiDifficultyBadge.innerText = "Failed";
            aiDifficultyBadge.style.backgroundColor = 'var(--danger)';
            aiRequiredSkills.innerHTML = '';
            aiTips.innerHTML = '';
            aiRedFlagsSection.classList.remove('hidden');
            aiRedFlags.innerHTML = `<li><span class="text-red">AI Agent Error:</span> ${apiResponse.error}</li>`;
            return; // Stop here, don't try to read the analysis dict
        }

        // Extract the actual AI dictionary from the response
        const analysis = apiResponse.analysis || {};

        // Populate fields
        aiAction.innerText = analysis.recommended_action || 'N/A';
        
        // Difficulty Badge Color
        aiDifficultyBadge.innerText = analysis.match_difficulty || 'Unknown';
        if(aiDifficultyBadge.innerText.includes('Easy')) aiDifficultyBadge.style.backgroundColor = 'var(--success)';
        else if(aiDifficultyBadge.innerText.includes('Challenging')) aiDifficultyBadge.style.backgroundColor = 'var(--warning)';
        else aiDifficultyBadge.style.backgroundColor = 'var(--info)';

        // Populate Lists
        aiRequiredSkills.innerHTML = (analysis.required_skills || []).map(s => `<li>${s}</li>`).join('');
        aiTips.innerHTML = (analysis.application_tips || []).map(t => `<li>${t}</li>`).join('');
        
        // Handle Red Flags
        const redFlags = analysis.red_flags || [];
        if (redFlags.length > 0 && redFlags[0] !== "") {
            aiRedFlagsSection.classList.remove('hidden');
            aiRedFlags.innerHTML = redFlags.map(f => `<li>${f}</li>`).join('');
        } else {
            aiRedFlagsSection.classList.add('hidden');
        }

    } catch (e) {
        console.error("Failed to parse AI Analysis JSON", e);
    }
}

// ==========================================================================
// Event Listeners (Clicks & Forms)
// ==========================================================================

// Open Modal
document.getElementById('addJobBtn').addEventListener('click', () => {
    jobForm.reset();
    analyzeBtn.disabled = true;
    jobModal.classList.add('active');
});

// Close Modal
document.getElementById('closeModalBtn').addEventListener('click', () => {
    jobModal.classList.remove('active');
});

// Handle Form Submission (Save Only button)
jobForm.addEventListener('submit', async (e) => {
    e.preventDefault(); // Stop the page from reloading
    await handleSaveJob(false);
});

// Handle Save & Analyze button
analyzeBtn.addEventListener('click', async () => {
    await handleSaveJob(true);
});

async function handleSaveJob(withAnalysis) {
    const jobData = {
        companyName: document.getElementById('companyName').value,
        jobTitle: document.getElementById('jobTitle').value,
        status: document.getElementById('status').value
    };
    
    const description = jobDescriptionInput.value;

    try {
        // 1. Create the job in the database
        const result = await createJob(jobData);
        
        if (result.success) {
            jobModal.classList.remove('active'); // Close modal
            
            if (withAnalysis && description.trim().length > 0) {
                // 2. If requested, trigger the Python AI Agent
                await triggerAiAnalysis(result.data.id, description);
            } else {
                showToast('Job saved successfully!', 'success');
                fetchJobs(); // Refresh table
            }
        } else {
            showToast(result.message, 'error');
        }
    } catch (error) {
        showToast('Error saving job', 'error');
    }
}

async function deleteJob(event, id) {
    event.stopPropagation(); // Prevent the row click event from firing
    
    if (!confirm('Are you sure you want to delete this job?')) return;

    try {
        const response = await fetch(`${API_BASE_URL}/${id}`, { method: 'DELETE' });
        const json = await response.json();
        
        if (json.success) {
            showToast('Job deleted', 'success');
            
            // Clear AI panel if it was showing the deleted job
            aiPlaceholder.classList.remove('hidden');
            aiContent.classList.add('hidden');
            aiPlaceholder.innerHTML = `
                <i class="fa-solid fa-robot pulse"></i>
                <h3>AI Insights</h3>
                <p>Select a job or add a new one with a description to generate AI insights and application tips.</p>
            `;

            fetchJobs();
        }
    } catch (error) {
        showToast('Error deleting job', 'error');
    }
}

// ==========================================================================
// Utilities
// ==========================================================================

function showToast(message, type = 'info') {
    const toast = document.getElementById('toast');
    const toastMessage = document.getElementById('toastMessage');
    
    toastMessage.innerText = message;
    
    // Change color based on type
    if (type === 'error') toast.style.borderLeft = '4px solid var(--danger)';
    else if (type === 'success') toast.style.borderLeft = '4px solid var(--success)';
    else toast.style.borderLeft = '4px solid var(--info)';

    toast.classList.add('show');
    
    // Hide after 4 seconds
    setTimeout(() => {
        toast.classList.remove('show');
    }, 4000);
}
