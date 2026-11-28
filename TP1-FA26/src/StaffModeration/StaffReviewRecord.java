package StaffModeration;

/*******
 * <p> Title: StaffReviewRecord Class. </p>
 * 
 * <p> Description: Encapsulates audit and transaction details for a staff review action,
 * including moderation flagging, resolution, feedback notes, technical verification badges,
 * and peer endorsements. Designed for TP3 staff governance workflows. </p>
 * 
 * <p> Copyright: Lynn Robert Carter © 2025 </p>
 * 
 * @author Pranjal Singh
 * @version 1.00 2026-11-11 Initial release for TP3 Staff Role Prototype
 */
public class StaffReviewRecord {

    // Unique review transaction identifier
    private int reviewId;
    
    // Target lesson identifier
    private int lessonId;
    
    // Username of the staff member performing the review
    private String reviewerUsername;
    
    // Action category: FLAG, RESOLVE, VERIFY, ENDORSE
    private String reviewType;
    
    // Actionable guidance or audit reasoning (5 to 500 characters)
    private String moderationNote;
    
    // ISO-8601 or formatted timestamp of when review was recorded
    private String reviewTimestamp;
    
    // Whether this action updated technical verification status
    private boolean verifiedStatus;
    
    // Snapshot of endorsement count after this review action
    private int updatedEndorsementCount;

    /**
     * Default constructor for serialization or reflection.
     */
    public StaffReviewRecord() {
    }

    /**
     * Parameterized constructor initializing all audit fields for a staff review action.
     * 
     * @param reviewId unique review sequence ID
     * @param lessonId target lesson ID
     * @param reviewerUsername staff member username
     * @param reviewType action type (FLAG, RESOLVE, VERIFY, ENDORSE)
     * @param moderationNote feedback or audit note
     * @param reviewTimestamp timestamp string
     * @param verifiedStatus verification state
     * @param updatedEndorsementCount endorsement count
     */
    public StaffReviewRecord(int reviewId, int lessonId, String reviewerUsername, 
                             String reviewType, String moderationNote, 
                             String reviewTimestamp, boolean verifiedStatus, 
                             int updatedEndorsementCount) {
        this.reviewId = reviewId;
        this.lessonId = lessonId;
        this.reviewerUsername = reviewerUsername;
        this.reviewType = reviewType;
        this.moderationNote = moderationNote;
        this.reviewTimestamp = reviewTimestamp;
        this.verifiedStatus = verifiedStatus;
        this.updatedEndorsementCount = updatedEndorsementCount;
    }

    public int getReviewId() { return reviewId; }
    public void setReviewId(int reviewId) { this.reviewId = reviewId; }

    public int getLessonId() { return lessonId; }
    public void setLessonId(int lessonId) { this.lessonId = lessonId; }

    public String getReviewerUsername() { return reviewerUsername; }
    public void setReviewerUsername(String reviewerUsername) { this.reviewerUsername = reviewerUsername; }

    public String getReviewType() { return reviewType; }
    public void setReviewType(String reviewType) { this.reviewType = reviewType; }

    public String getModerationNote() { return moderationNote; }
    public void setModerationNote(String moderationNote) { this.moderationNote = moderationNote; }

    public String getReviewTimestamp() { return reviewTimestamp; }
    public void setReviewTimestamp(String reviewTimestamp) { this.reviewTimestamp = reviewTimestamp; }

    public boolean isVerifiedStatus() { return verifiedStatus; }
    public void setVerifiedStatus(boolean verifiedStatus) { this.verifiedStatus = verifiedStatus; }

    public int getUpdatedEndorsementCount() { return updatedEndorsementCount; }
    public void setUpdatedEndorsementCount(int updatedEndorsementCount) { 
        this.updatedEndorsementCount = updatedEndorsementCount; 
    }

    @Override
    public String toString() {
        return "StaffReviewRecord [reviewId=" + reviewId + ", lessonId=" + lessonId 
                + ", reviewer=" + reviewerUsername + ", type=" + reviewType 
                + ", verified=" + verifiedStatus + ", endorsements=" + updatedEndorsementCount 
                + ", note=" + moderationNote + "]";
    }
}
