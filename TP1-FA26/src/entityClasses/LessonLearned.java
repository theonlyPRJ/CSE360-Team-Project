package entityClasses;

/*******
 * <p> Title: LessonLearned Entity Class. </p>
 * 
 * <p> Description: Encapsulates all data attributes for an individual Lesson Learned.
 * Satisfies Contributor Phase Two User Stories (US-HW2-01 through US-HW2-04),
 * supports experiential effort tracking and curator field-level/full-lesson locking
 * (TP3 Epic 5: US-S5.1, US-S5.2), and provides forward compatibility for TP3 moderation,
 * peer review endorsements, and staff verification epics. </p>
 * 
 * <p> Tested By: {@code testing.Epic5LockingJUnitTest},
 * {@code testing.ContributorTestingAutomation}, and Manual Tests MT-01 through MT-03. </p>
 * 
 * <p> Copyright: Lynn Robert Carter © 2025 </p>
 * 
 * @author Pranjal Singh
 * @author Sanidhya Tiwari
 * @author Gauri Taneja
 * @author Junbo You
 * 
 * @version 3.00    2026-11-29 Added field-level locking, lock reason, and delete guard helpers for TP3 Epic 5.
 */
public class LessonLearned {

    // =========================================================================
    // 1. CORE CONTRIBUTOR ATTRIBUTES (Phase Two Baseline)
    // =========================================================================

    /** Primary key unique identifier in persistent relational database. */
    private int id;

    /** Concise summary title of the lesson learned (4-64 characters). */
    private String title;

    /** Comprehensive descriptive body of the lesson (10-1000 characters). */
    private String description;

    /** Username of the contributing team member author. */
    private String author;

    /** Functional technical category or domain (e.g., GUI, Architecture, Database). */
    private String category;

    /** Creation timestamp in epoch milliseconds. */
    private long createdAt;

    // =========================================================================
    // 2. EXPERIENCE & EFFORT TRACKING ATTRIBUTES
    // =========================================================================

    /** Contextual narrative detailing engineering experiences and nuances. */
    private String experienceDetails = "";

    /** Quantitative effort metric measuring time invested in minutes. */
    private int timeSpentMinutes = 0;

    /** Narrative or qualitative assessment of team collaborative effort. */
    private String teamEffort = "";

    // =========================================================================
    // 3. CURATOR & STAFF LOCKING ATTRIBUTES (TP3 Epic 5: US-S5.1, US-S5.2)
    // =========================================================================

    /** Status flag indicating whether the entire lesson is locked from modification or deletion. */
    private boolean isLocked = false;

    /** Status flag indicating whether the title field is locked by a curator. */
    private boolean isTitleLocked = false;

    /** Status flag indicating whether the description field is locked by a curator. */
    private boolean isDescriptionLocked = false;
    
    /** Curator-approved or AI-generated search tags and semantic keywords. */
    private String searchTags = "";

    /** AI-refined and curator-edited lesson description content. */
    private String refinedContent = "";

    /** Status flag indicating whether the category field is locked by a curator. */
    private boolean isCategoryLocked = false;

    /** Status flag indicating whether the experience and effort fields are locked by a curator. */
    private boolean isExperienceLocked = false;

    /** Optional curator note explaining why the lesson or field was locked. */
    private String lockReason = "";

    /** Username of the curator or staff member who last applied a lock. */
    private String lockedBy = "";

    // =========================================================================
    // 4. FORWARD-COMPATIBLE ATTRIBUTES FOR TP3 EPICS (Rubric 3.3)
    // =========================================================================

    /** Flag indicating administrative review or moderation requirement. */
    private boolean isFlagged = false;

    /** Administrative explanation note justifying moderation or flag. */
    private String moderationNote = "";

    /** Aggregate count of community peer endorsements. */
    private int endorsementCount = 0;

    /** Status indicating senior staff or curator verification. */
    private boolean isVerified = false;

    // =========================================================================
    // CONSTRUCTORS
    // =========================================================================

    /**
     * Default constructor initializing default attribute states and sentinel values.
     */
    public LessonLearned() {
        this.id = -1;
        this.title = "";
        this.description = "";
        this.author = "";
        this.category = "";
        this.createdAt = System.currentTimeMillis();
        this.experienceDetails = "";
        this.timeSpentMinutes = 0;
        this.teamEffort = "";
        this.isLocked = false;
        this.isTitleLocked = false;
        this.isDescriptionLocked = false;
        this.isCategoryLocked = false;
        this.isExperienceLocked = false;
        this.lockReason = "";
        this.lockedBy = "";
        this.isFlagged = false;
        this.moderationNote = "";
        this.endorsementCount = 0;
        this.isVerified = false;
    }

    /**
     * Parameterized constructor for new lesson creation before persistent database insertion.
     * 
     * @param title concise title (4 to 64 chars)
     * @param description comprehensive descriptive body (10 to 1000 chars)
     * @param author contributor username
     * @param category functional category identifier
     */
    public LessonLearned(String title, String description, String author, String category) {
        this(-1, title, description, author, category, System.currentTimeMillis());
    }

    /**
     * Full parameterized constructor for reconstructing persistent records from database queries.
     * 
     * @param id primary key identifier
     * @param title concise title
     * @param description descriptive body
     * @param author contributor username
     * @param category functional category identifier
     * @param createdAt creation timestamp in milliseconds
     */
    public LessonLearned(int id, String title, String description, String author, String category, long createdAt) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.author = author;
        this.category = category;
        this.createdAt = createdAt;
        this.experienceDetails = "";
        this.timeSpentMinutes = 0;
        this.teamEffort = "";
        this.isLocked = false;
        this.isTitleLocked = false;
        this.isDescriptionLocked = false;
        this.isCategoryLocked = false;
        this.isExperienceLocked = false;
        this.lockReason = "";
        this.lockedBy = "";
        this.isFlagged = false;
        this.moderationNote = "";
        this.endorsementCount = 0;
        this.isVerified = false;
    }

    // =========================================================================
    // CORE GETTERS AND SETTERS
    // =========================================================================

    /**
     * Returns the primary key unique identifier.
     * 
     * @return integer record id
     */
    public int getId() {
        return id;
    }

    /**
     * Sets the primary key unique identifier.
     * 
     * @param id integer record id
     */
    public void setId(int id) {
        this.id = id;
    }

    /**
     * Returns the concise title string.
     * 
     * @return title string
     */
    public String getTitle() {
        return title;
    }

    /**
     * Sets the concise title string.
     * 
     * @param title title string (4 to 64 chars)
     */
    public void setTitle(String title) {
        this.title = title;
    }

    /**
     * Returns the descriptive body text.
     * 
     * @return description body text
     */
    public String getDescription() {
        return description;
    }

    /**
     * Sets the descriptive body text.
     * 
     * @param description description string (10 to 1000 chars)
     */
    public void setDescription(String description) {
        this.description = description;
    }

    /**
     * Returns the author username.
     * 
     * @return author username string
     */
    public String getAuthor() {
        return author;
    }

    /**
     * Sets the author username.
     * 
     * @param author author username string
     */
    public void setAuthor(String author) {
        this.author = author;
    }

    /**
     * Returns the functional category identifier.
     * 
     * @return category string
     */
    public String getCategory() {
        return category;
    }

    /**
     * Sets the functional category identifier.
     * 
     * @param category category identifier string
     */
    public void setCategory(String category) {
        this.category = category;
    }

    /**
     * Returns the creation timestamp in milliseconds.
     * 
     * @return epoch timestamp in milliseconds
     */
    public long getCreatedAt() {
        return createdAt;
    }

    /**
     * Sets the creation timestamp in milliseconds.
     * 
     * @param createdAt epoch timestamp in milliseconds
     */
    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }

    // =========================================================================
    // EXPERIENCE & EFFORT GETTERS AND SETTERS
    // =========================================================================

    /**
     * Returns the narrative experience details.
     * 
     * @return experience details string
     */
    public String getExperienceDetails() {
        return experienceDetails;
    }

    /**
     * Sets the narrative experience details.
     * 
     * @param experienceDetails experience details string
     */
    public void setExperienceDetails(String experienceDetails) {
        this.experienceDetails = (experienceDetails != null) ? experienceDetails : "";
    }

    /**
     * Returns the quantitative time spent in minutes.
     * 
     * @return integer time in minutes
     */
    public int getTimeSpentMinutes() {
        return timeSpentMinutes;
    }

    /**
     * Sets the quantitative time spent in minutes.
     * 
     * @param timeSpentMinutes integer time in minutes
     */
    public void setTimeSpentMinutes(int timeSpentMinutes) {
        this.timeSpentMinutes = Math.max(0, timeSpentMinutes);
    }

    /**
     * Returns the qualitative team effort narrative.
     * 
     * @return team effort narrative string
     */
    public String getTeamEffort() {
        return teamEffort;
    }

    /**
     * Sets the qualitative team effort narrative.
     * 
     * @param teamEffort team effort string
     */
    public void setTeamEffort(String teamEffort) {
        this.teamEffort = (teamEffort != null) ? teamEffort : "";
    }

    // =========================================================================
    // CURATOR LOCKING GETTERS, SETTERS, AND HELPERS (TP3 Epic 5)
    // =========================================================================

    /**
     * Evaluates whether the entire lesson is locked from modification.
     * 
     * @return true if locked, false otherwise
     */
    public boolean isLocked() {
        return isLocked;
    }

    /**
     * Sets the global lock status for this lesson.
     * 
     * @param isLocked boolean lock state
     */
    public void setLocked(boolean isLocked) {
        this.isLocked = isLocked;
    }

    /**
     * Evaluates whether the title field is individually locked by a curator.
     * 
     * @return true if title is locked, false otherwise
     */
    public boolean isTitleLocked() {
        return isTitleLocked;
    }

    /**
     * Sets the lock status for the title field.
     * 
     * @param isTitleLocked boolean title lock state
     */
    public void setTitleLocked(boolean isTitleLocked) {
        this.isTitleLocked = isTitleLocked;
    }

    /**
     * Evaluates whether the description field is locked by curators.
     * 
     * @return true if description locked, false otherwise
     */
    public boolean isDescriptionLocked() {
        return isDescriptionLocked;
    }

    /**
     * Sets the description lock status for this lesson.
     * 
     * @param isDescriptionLocked boolean description lock state
     */
    public void setDescriptionLocked(boolean isDescriptionLocked) {
        this.isDescriptionLocked = isDescriptionLocked;
    }

    /**
     * Evaluates whether the category field is locked by curators.
     * 
     * @return true if category locked, false otherwise
     */
    public boolean isCategoryLocked() {
        return isCategoryLocked;
    }

    /**
     * Sets the category lock status for this lesson.
     * 
     * @param isCategoryLocked boolean category lock state
     */
    public void setCategoryLocked(boolean isCategoryLocked) {
        this.isCategoryLocked = isCategoryLocked;
    }

    /**
     * Evaluates whether the experience and effort fields are locked by curators.
     * 
     * @return true if experience fields are locked, false otherwise
     */
    public boolean isExperienceLocked() {
        return isExperienceLocked;
    }

    /**
     * Sets the experience and effort lock status for this lesson.
     * 
     * @param isExperienceLocked boolean experience lock state
     */
    public void setExperienceLocked(boolean isExperienceLocked) {
        this.isExperienceLocked = isExperienceLocked;
    }

    /**
     * Returns the optional lock reason attached by a curator.
     * 
     * @return lock reason string (empty if none provided)
     */
    public String getLockReason() {
        return lockReason;
    }

    /**
     * Sets the optional lock reason attached by a curator.
     * 
     * @param lockReason curator explanation string
     */
    public void setLockReason(String lockReason) {
        this.lockReason = (lockReason != null) ? lockReason.trim() : "";
    }

    /**
     * Returns the username of the curator who applied the lock.
     * 
     * @return curator username string
     */
    public String getLockedBy() {
        return lockedBy;
    }

    /**
     * Sets the username of the curator who applied the lock.
     * 
     * @param lockedBy curator username string
     */
    public void setLockedBy(String lockedBy) {
        this.lockedBy = (lockedBy != null) ? lockedBy.trim() : "";
    }

    /**
     * Checks whether the full lesson or any individual field is currently locked.
     * Used by US-S5.2 to disable deletion whenever any part of a lesson is locked.
     * 
     * @return true if full lesson or any field is locked, false if completely unlocked
     */
    public boolean hasAnyLockedField() {
        return isLocked || isTitleLocked || isDescriptionLocked || isCategoryLocked || isExperienceLocked;
    }

    /**
     * Checks whether a specific named field is locked, accounting for full-lesson locks.
     * 
     * @param fieldName logical field name ("title", "description", "category", "experience")
     * @return true if the field is locked directly or via full-lesson lock
     */
    public boolean isFieldLocked(String fieldName) {
        // A full-lesson lock overrides individual field flags so callers only need one check
        if (isLocked) {
            return true;
        }
        if (fieldName == null) {
            return false;
        }
        switch (fieldName.trim().toLowerCase()) {
            case "title":
                return isTitleLocked;
            case "description":
                return isDescriptionLocked;
            case "category":
                return isCategoryLocked;
            case "experience":
            case "effort":
                return isExperienceLocked;
            default:
                return false;
        }
    }

    /**
     * Determines whether a contributor is permitted to delete this lesson.
     * Per US-S5.2, deletion is blocked if the lesson or any of its fields is locked.
     * 
     * @return true if no locks are active, false if deletion is blocked
     */
    public boolean canDelete() {
        return !hasAnyLockedField();
    }

    /**
     * Applies or removes a full-lesson lock with an optional reason and curator username.
     * 
     * @param locked true to lock the entire lesson, false to unlock
     * @param reason optional explanation for the lock
     * @param curatorName username of the curator performing the action
     */
    public void applyFullLock(boolean locked, String reason, String curatorName) {
        this.isLocked = locked;
        if (locked) {
            setLockReason(reason);
            setLockedBy(curatorName);
        } else if (!hasAnyLockedField()) {
            // Clear reason metadata only when no field-level locks remain active
            this.lockReason = "";
            this.lockedBy = "";
        }
    }

    /**
     * Applies or removes a field-level lock for a single attribute.
     * 
     * @param fieldName logical field name ("title", "description", "category", "experience")
     * @param locked true to lock the field, false to unlock
     * @param reason optional explanation for the lock
     * @param curatorName username of the curator performing the action
     * @return true if fieldName matched a supported field, false otherwise
     */
    public boolean applyFieldLock(String fieldName, boolean locked, String reason, String curatorName) {
        if (fieldName == null) {
            return false;
        }
        switch (fieldName.trim().toLowerCase()) {
            case "title":
                this.isTitleLocked = locked;
                break;
            case "description":
                this.isDescriptionLocked = locked;
                break;
            case "category":
                this.isCategoryLocked = locked;
                break;
            case "experience":
            case "effort":
                this.isExperienceLocked = locked;
                break;
            default:
                return false;
        }
        if (locked) {
            if (reason != null && !reason.trim().isEmpty()) {
                setLockReason(reason);
            }
            if (curatorName != null && !curatorName.trim().isEmpty()) {
                setLockedBy(curatorName);
            }
        } else if (!hasAnyLockedField()) {
            this.lockReason = "";
            this.lockedBy = "";
        }
        return true;
    }

    // =========================================================================
    // TP3 FORWARD-COMPATIBLE GETTERS AND SETTERS (Rubric 3.3)
    // =========================================================================

    public String getSearchTags() { 
    	return searchTags; 
    }
    
    public void setSearchTags(String searchTags) { 
    	this.searchTags = (searchTags != null) ? searchTags : ""; 
    }

    public String getRefinedContent() {
    	return refinedContent; 
    }
    
    public void setRefinedContent(String refinedContent) {
    	this.refinedContent = (refinedContent != null) ? refinedContent : ""; 
    }

    /**
     * Evaluates whether this record has been flagged for administrative review.
     * 
     * @return true if flagged, false otherwise
     */
    public boolean isFlagged() {
        return isFlagged;
    }

    /**
     * Sets the administrative review flag on this record.
     * 
     * @param isFlagged boolean flag state
     */
    public void setFlagged(boolean isFlagged) {
        this.isFlagged = isFlagged;
    }

    /**
     * Returns the administrative moderation explanation note.
     * 
     * @return moderation note string
     */
    public String getModerationNote() {
        return moderationNote;
    }

    /**
     * Sets the administrative moderation explanation note.
     * 
     * @param moderationNote moderation explanation string
     */
    public void setModerationNote(String moderationNote) {
        this.moderationNote = (moderationNote != null) ? moderationNote : "";
    }

    /**
     * Returns the aggregate count of community peer endorsements.
     * 
     * @return peer endorsement counter value
     */
    public int getEndorsementCount() {
        return endorsementCount;
    }

    /**
     * Sets the aggregate count of community peer endorsements.
     * 
     * @param endorsementCount integer counter value
     */
    public void setEndorsementCount(int endorsementCount) {
        this.endorsementCount = Math.max(0, endorsementCount);
    }

    /**
     * Evaluates whether this lesson has been officially verified by staff or curators.
     * 
     * @return true if verified, false otherwise
     */
    public boolean isVerified() {
        return isVerified;
    }

    /**
     * Sets the staff technical verification flag.
     * 
     * @param isVerified boolean verification state
     */
    public void setVerified(boolean isVerified) {
        this.isVerified = isVerified;
    }
}