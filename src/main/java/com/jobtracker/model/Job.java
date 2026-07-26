package com.jobtracker.model;

// JPA (Java Persistence API) annotations — these tell Hibernate how to map this class to the DB
import jakarta.persistence.*;

// For auto-populating timestamps when a record is created/updated
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * Job — The core domain entity of our application.
 *
 * This class represents a single job application entry in the tracker.
 *
 * @Entity tells Spring/Hibernate: "This class maps to a database table."
 * @Table(name = "jobs") explicitly names the table "jobs".
 *   Without @Table, Hibernate would use the class name ("job") by default.
 *   Being explicit is better practice — it avoids surprises.
 *
 * SOLID Principle — Single Responsibility:
 *   This class only holds job application data. It has no business logic,
 *   no HTTP handling, no database query code. Those belong in other layers.
 *
 * Design Pattern — Rich Domain Model:
 *   We keep all data-related concerns here (field names, constraints, timestamps).
 *   This makes the rest of the code cleaner and easier to change.
 */
@Entity
@Table(name = "jobs")
public class Job {

    /**
     * id — The unique identifier for each job application.
     *
     * @Id marks this field as the PRIMARY KEY in the database table.
     * @GeneratedValue tells Hibernate to auto-generate the ID value.
     *   GenerationType.IDENTITY means the database itself generates the ID
     *   (using an auto-increment column). We never set this manually.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * companyName — The name of the company you applied to.
     *
     * @Column(nullable = false) means this field is REQUIRED — Hibernate
     * will throw an error if you try to save a Job without a company name.
     * This enforces data integrity at the database level.
     */
    @Column(nullable = false)
    private String companyName;

    /**
     * jobTitle — The title of the position you applied for.
     * Example: "Software Engineer Intern", "Backend Developer"
     */
    @Column(nullable = false)
    private String jobTitle;

    /**
     * status — Where you are in the application process.
     * Examples: "Applied", "Phone Screen", "Interview", "Offer", "Rejected"
     *
     * We use String for now. In a later step, we could upgrade this to an
     * Enum for stricter validation — that's a clean SOLID refactor we can do later.
     */
    @Column(nullable = false)
    private String status;

    /**
     * jobDescriptionUrl — Optional link to the original job posting.
     * The AI agent (Phase 2) will fetch and analyze this URL.
     */
    @Column
    private String jobDescriptionUrl;

    /**
     * notes — Free-text notes about this application.
     * @Column(length = 2000) increases the DB column size from the default 255 chars.
     * 'columnDefinition = "TEXT"' tells H2/Hibernate to use a TEXT type (unlimited length).
     */
    @Column(columnDefinition = "TEXT")
    private String notes;

    /**
     * aiAnalysis — Will store the AI agent's analysis of the job description.
     * This field will be populated in Phase 3 when we connect the Python agent.
     * We define it now to avoid changing our database schema later.
     */
    @Column(columnDefinition = "TEXT")
    private String aiAnalysis;

    /**
     * appliedDate — When you applied. Separate from the record creation date.
     * Nullable because you might log a job before actually applying.
     */
    @Column
    private LocalDateTime appliedDate;

    /**
     * createdAt — Automatically set by Hibernate when the record is first saved.
     * @CreationTimestamp: Hibernate fills this in — you never set it manually.
     * updatable = false: Once set, this value can never be changed. Good audit trail.
     */
    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;

    /**
     * updatedAt — Automatically updated by Hibernate every time the record changes.
     * @UpdateTimestamp: Hibernate refreshes this on every save/update.
     */
    @UpdateTimestamp
    @Column
    private LocalDateTime updatedAt;


    // =========================================================================
    // CONSTRUCTORS
    // =========================================================================

    /**
     * No-argument constructor — REQUIRED by JPA/Hibernate.
     * Hibernate needs to create empty instances when loading data from the DB.
     * Even if we never call this in our own code, JPA needs it to exist.
     */
    public Job() {}

    /**
     * Convenience constructor for the fields we always need.
     * Makes it easy to create a Job with the minimum required data.
     */
    public Job(String companyName, String jobTitle, String status) {
        this.companyName = companyName;
        this.jobTitle = jobTitle;
        this.status = status;
    }


    // =========================================================================
    // GETTERS AND SETTERS
    // =========================================================================
    // These follow the JavaBean convention: get/set + FieldName.
    // They provide controlled access to private fields (Encapsulation — OOP principle).
    // Spring/Jackson uses these automatically when converting objects to/from JSON.

    public Long getId() { return id; }

    // Note: No setId() — we never want external code to set the ID manually.
    // It's always auto-generated by the database.

    public String getCompanyName() { return companyName; }
    public void setCompanyName(String companyName) { this.companyName = companyName; }

    public String getJobTitle() { return jobTitle; }
    public void setJobTitle(String jobTitle) { this.jobTitle = jobTitle; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getJobDescriptionUrl() { return jobDescriptionUrl; }
    public void setJobDescriptionUrl(String jobDescriptionUrl) { this.jobDescriptionUrl = jobDescriptionUrl; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public String getAiAnalysis() { return aiAnalysis; }
    public void setAiAnalysis(String aiAnalysis) { this.aiAnalysis = aiAnalysis; }

    public LocalDateTime getAppliedDate() { return appliedDate; }
    public void setAppliedDate(LocalDateTime appliedDate) { this.appliedDate = appliedDate; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }

    // No setters for createdAt/updatedAt — Hibernate manages these automatically.


    // =========================================================================
    // toString() — For debugging
    // =========================================================================

    /**
     * toString() — Returns a human-readable description of this object.
     * Useful when printing a Job to the console for debugging.
     * Spring also uses this in log messages.
     */
    @Override
    public String toString() {
        return "Job{" +
                "id=" + id +
                ", companyName='" + companyName + '\'' +
                ", jobTitle='" + jobTitle + '\'' +
                ", status='" + status + '\'' +
                ", createdAt=" + createdAt +
                '}';
    }
}
