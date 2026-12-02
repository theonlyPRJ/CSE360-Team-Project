package database;

import java.sql.*;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.sql.Connection;

import entityClasses.User;

import entityClasses.LessonLearned;

/*******
 * <p> Title: Database Class. </p>
 * 
 * <p> Description: This is an in-memory database built on H2. Detailed documentation of H2 can
 * be found at https://www.h2database.com/html/main.html (Click on "PDF (2MB)" on the l3ft side
 * of the page under the heading "Reference" for a PDF of 438 pages.) This class leverages H2
 * and provides numerous special supporting methods.
 * </p>
 * 
 * <p> Copyright: Lynn Robert Carter © 2025 </p>
 * 
 * @author Lynn Robert Carter
 * 
 * @version 2.00 2025-04-29 Updated and expanded from the version produce by Pravalika 
 * Mukkiri and Ishwarya Hidkimath Basavaraj
 * @version 2.01 2025-12-17 Minor updates for Spring 2026
 */

/*
 * The Database class is responsible for establishing and managing the connection to the database,
 * and performing operations such as user registration, login validation, handling invitation 
 * codes, and numerous other database related functions.
 */
public class Database {

    // JDBC driver name and database URL 
    static final String JDBC_DRIVER = "org.h2.Driver"; 
    static final String DB_URL = "jdbc:h2:~/FoundationDatabase"; 

    // Database credentials 
    static final String USER = "sa"; 
    static final String PASS = ""; 

    // Shared variables used within this class
    private Connection connection = null; // Singleton to access the database 
    private Statement statement = null; // The H2 Statement is used to construct queries
    
    // These are the easily accessible attributes of the currently logged-in user
    // This is only useful for single user applications
    private String currentUsername;
    private String currentPassword;
    private String currentFirstName;
    private String currentMiddleName;
    private String currentLastName;
    private String currentPreferredFirstName;
    private String currentEmailAddress;
    private boolean currentAdminRole;
    private boolean currentNewRole1;
    private boolean currentNewRole2;
    private boolean currentCuratorRole;

    /*******
     * <p> Method: Database </p>
     * 
     * <p> Description: The default constructor used to establish this singleton object.</p>
     * 
     */
    public Database () {
        
    }
    
    
    
    
/*******
 * <p> Method: connectToDatabase </p>
 * 
 * <p> Description: Used to establish the in-memory instance of the H2 database from secondary
 * storage.</p>
 *
 * @throws SQLException when the DriverManager is unable to establish a connection
 * 
 */
    public void connectToDatabase() throws SQLException {
        try {
            Class.forName(JDBC_DRIVER); // Load the JDBC driver
            connection = DriverManager.getConnection(DB_URL, USER, PASS);
            statement = connection.createStatement(); 
            // You can use this command to clear the database and restart from fresh.
            //statement.execute("DROP ALL OBJECTS");

            createTables(); // Create the necessary tables if they don't exist
        } catch (ClassNotFoundException e) {
            System.err.println("JDBC Driver not found: " + e.getMessage());
        }
    }

    
/*******
 * <p> Method: createTables </p>
 * 
 * <p> Description: Used to create new instances of the database tables used by this class, including OTP fields.</p>
 * 
 */
    private void createTables() throws SQLException {
        // Create the user database with curatorRole and OTP fields
        String userTable = "CREATE TABLE IF NOT EXISTS userDB ("
        		+ "id INT AUTO_INCREMENT PRIMARY KEY, "
                + "userName VARCHAR(255) UNIQUE, "
                + "password VARCHAR(255), "
                + "firstName VARCHAR(255), "
                + "middleName VARCHAR(255), "
                + "lastName VARCHAR (255), "
                + "preferredFirstName VARCHAR(255), "
                + "emailAddress VARCHAR(255), "
                + "adminRole BOOL DEFAULT FALSE, "
                + "newRole1 BOOL DEFAULT FALSE, "
                + "newRole2 BOOL DEFAULT FALSE, "
                + "curatorRole BOOL DEFAULT FALSE, "
                + "oneTimePassword VARCHAR(255) DEFAULT NULL, "
                + "isOtpActive BOOL DEFAULT FALSE)";
        statement.execute(userTable);
        
        // LessonsLearned table updated with experience, locking, and TP3 AI curator fields
        String lessonsTable = "CREATE TABLE IF NOT EXISTS lessonsLearned ("
                + "id INT AUTO_INCREMENT PRIMARY KEY, "
                + "title VARCHAR(255) NOT NULL, "
                + "description CLOB NOT NULL, "
                + "author VARCHAR(255) NOT NULL, "
                + "category VARCHAR(255) NOT NULL, "
                + "createdAt BIGINT NOT NULL, "
                + "experienceDetails CLOB, "
                + "timeSpentMinutes INT DEFAULT 0, "
                + "teamEffort VARCHAR(255), "
                + "isLocked BOOLEAN DEFAULT FALSE, "
				+ "isTitleLocked BOOLEAN DEFAULT FALSE, "
				+ "isDescriptionLocked BOOLEAN DEFAULT FALSE, "
				+ "isCategoryLocked BOOLEAN DEFAULT FALSE, "
				+ "isExperienceLocked BOOLEAN DEFAULT FALSE, "
				+ "lockReason VARCHAR(500) DEFAULT '', "
				+ "lockedBy VARCHAR(255) DEFAULT '', "
				+ "searchTags CLOB, "
				+ "refinedContent CLOB)";
		statement.execute(lessonsTable);
		
		// Create the merged statistics table for Epic 3 & 4
	    String mergedStatsTable = "CREATE TABLE IF NOT EXISTS mergedStatistics ("
	            + "id INT AUTO_INCREMENT PRIMARY KEY, "
	            + "parentLessonId INT DEFAULT 0, "
	            + "category VARCHAR(255) NOT NULL, "
	            + "sourceLessonIds VARCHAR(500) NOT NULL, "
	            + "instanceCount INT NOT NULL, "
	            + "meanMinutes DOUBLE NOT NULL, "
	            + "medianMinutes DOUBLE NOT NULL, "
	            + "minMinutes INT NOT NULL, "
	            + "maxMinutes INT NOT NULL, "
	            + "combinedEffortSummary CLOB, "
	            + "internalAssessmentNote CLOB, "
	            + "isVisibleToContributor BOOLEAN DEFAULT FALSE NOT NULL, "
	            + "createdByCurator VARCHAR(255) NOT NULL, "
	            + "createdAt BIGINT NOT NULL"
	            + ")";
	    statement.execute(mergedStatsTable);

		// Ensure column additions for existing H2 database files
		try {
			statement.execute("ALTER TABLE userDB ADD COLUMN IF NOT EXISTS oneTimePassword VARCHAR(255) DEFAULT NULL");
			statement.execute("ALTER TABLE userDB ADD COLUMN IF NOT EXISTS isOtpActive BOOL DEFAULT FALSE");
			statement.execute("ALTER TABLE userDB ADD COLUMN IF NOT EXISTS curatorRole BOOL DEFAULT FALSE");
			statement.execute("ALTER TABLE lessonsLearned ADD COLUMN IF NOT EXISTS isTitleLocked BOOLEAN DEFAULT FALSE");
			statement.execute("ALTER TABLE lessonsLearned ADD COLUMN IF NOT EXISTS isCategoryLocked BOOLEAN DEFAULT FALSE");
			statement.execute("ALTER TABLE lessonsLearned ADD COLUMN IF NOT EXISTS isExperienceLocked BOOLEAN DEFAULT FALSE");
			statement.execute("ALTER TABLE lessonsLearned ADD COLUMN IF NOT EXISTS lockReason VARCHAR(500) DEFAULT ''");
			statement.execute("ALTER TABLE lessonsLearned ADD COLUMN IF NOT EXISTS lockedBy VARCHAR(255) DEFAULT ''");
			statement.execute("ALTER TABLE lessonsLearned ADD COLUMN IF NOT EXISTS searchTags CLOB");
			statement.execute("ALTER TABLE lessonsLearned ADD COLUMN IF NOT EXISTS refinedContent CLOB");

        } catch (SQLException ignored) {
            // Columns already exist in current schema
        }

        // Create the invitation codes table
        String invitationCodesTable = "CREATE TABLE IF NOT EXISTS InvitationCodes ("
                + "code VARCHAR(10) PRIMARY KEY, "
                + "emailAddress VARCHAR(255), "
                + "role VARCHAR(10))";
        statement.execute(invitationCodesTable);
    }


/*******
 * <p> Method: isDatabaseEmpty </p>
 * 
 * <p> Description: If the user database has no rows, true is returned, else false.</p>
 * 
 * @return true if the database is empty, else it returns false
 * 
 */
    public boolean isDatabaseEmpty() {
        String query = "SELECT COUNT(*) AS count FROM userDB";
        try {
            ResultSet resultSet = statement.executeQuery(query);
            if (resultSet.next()) {
                return resultSet.getInt("count") == 0;
            }
        } catch (SQLException e) {
            return false;
        }
        return true;
    }
    
    
/*******
 * <p> Method: getNumberOfUsers </p>
 * 
 * <p> Description: Returns an integer of the number of users currently in the user database. </p>
 * 
 * @return the number of user records in the database.
 * 
 */
    public int getNumberOfUsers() {
        String query = "SELECT COUNT(*) AS count FROM userDB";
        try {
            ResultSet resultSet = statement.executeQuery(query);
            if (resultSet.next()) {
                return resultSet.getInt("count");
            }
        } catch (SQLException e) {
            return 0;
        }
        return 0;
    }

/*******
 * <p> Method: register(User user) </p>
 * 
 * <p> Description: Creates a new row in the database using the user parameter. </p>
 * 
 * @throws SQLException when there is an issue creating the SQL command or executing it.
 * 
 * @param user specifies a user object to be added to the database.
 * 
 */
    public void register(User user) throws SQLException {
    	String insertUser = "INSERT INTO userDB (userName, password, firstName, middleName, "
                + "lastName, preferredFirstName, emailAddress, adminRole, newRole1, newRole2, curatorRole) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement pstmt = connection.prepareStatement(insertUser)) {
            currentUsername = user.getUserName();
            pstmt.setString(1, currentUsername);
            currentPassword = user.getPassword();
            pstmt.setString(2, currentPassword);
            currentFirstName = user.getFirstName();
            pstmt.setString(3, currentFirstName);
            currentMiddleName = user.getMiddleName(); 
            pstmt.setString(4, currentMiddleName);
            currentLastName = user.getLastName();
            pstmt.setString(5, currentLastName);
            currentPreferredFirstName = user.getPreferredFirstName();
            pstmt.setString(6, currentPreferredFirstName);
            currentEmailAddress = user.getEmailAddress();
            pstmt.setString(7, currentEmailAddress);
            pstmt.setBoolean(8, user.getAdminRole());
            pstmt.setBoolean(9, user.getNewRole1());
            pstmt.setBoolean(10, user.getNewRole2());
            pstmt.setBoolean(11, user.getCuratorRole()); // Added
            
            pstmt.executeUpdate();
        }
        
    }
    
/*******
 * <p> Method: List getUserList() </p>
 * 
 * <P> Description: Generate an List of Strings, one for each user in the database,
 * starting with "&lt;Select User&gt;" at the start of the list. </p>
 * 
 * @return a list of userNames found in the database.
 */
    public List<String> getUserList () {
        List<String> userList = new ArrayList<String>();
        userList.add("<Select a User>");
        String query = "SELECT userName FROM userDB";
        try (PreparedStatement pstmt = connection.prepareStatement(query)) {
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                userList.add(rs.getString("userName"));
            }
        } catch (SQLException e) {
            return null;
        }
        return userList;
    }

/*******
 * <p> Method: boolean loginAdmin(User user) </p>
 * 
 * <p> Description: Check to see that a user with the specified username, password, and role
 * is the same as a row in the table for the username, password, and role. </p>
 * 
 * @param user specifies the specific user that should be logged in playing the Admin role.
 * 
 * @return true if the specified user has been logged in as an Admin else false.
 * 
 */
    public boolean loginAdmin(User user){
        // Validates an admin user's login credentials so the user can login in as an Admin.
        String query = "SELECT * FROM userDB WHERE userName = ? AND password = ? AND "
                + "adminRole = TRUE";
        try (PreparedStatement pstmt = connection.prepareStatement(query)) {
            pstmt.setString(1, user.getUserName());
            pstmt.setString(2, user.getPassword());
            ResultSet rs = pstmt.executeQuery();
            return rs.next(); // If a row is returned, rs.next() will return true 
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }
    
    
/*******
 * <p> Method: boolean loginRole1(User user) </p>
 * 
 * <p> Description: Check to see that a user with the specified username, password, and role
 * is the same as a row in the table for the username, password, and role. </p>
 * 
 * @param user specifies the specific user that should be logged in playing the Student/Contributor role.
 * 
 * @return true if the specified user has been logged in as Student/Contributor else false.
 * 
 */
    public boolean loginRole1(User user) {
        // Validates a student user's login credentials.
        String query = "SELECT * FROM userDB WHERE userName = ? AND password = ? AND "
                + "newRole1 = TRUE";
        try (PreparedStatement pstmt = connection.prepareStatement(query)) {
            pstmt.setString(1, user.getUserName());
            pstmt.setString(2, user.getPassword());
            ResultSet rs = pstmt.executeQuery();
            return rs.next();
        } catch (SQLException e) {
               e.printStackTrace();
        }
        return false;
    }

    // Validates a contributor user's login credentials.
    public boolean loginContributor(User user) {
        return loginRole1(user);
    }

    /*******
     * <p> Method: boolean loginRole2(User user) </p>
     * 
     * <p> Description: Check to see that a user with the specified username, password, and role
     * is the same as a row in the table for the username, password, and role. </p>
     * 
     * @param user specifies the specific user that should be logged in playing the Reviewer/Viewer role.
     * 
     * @return true if the specified user has been logged in as Reviewer/Viewer else false.
     * 
     */
    // Validates a reviewer user's login credentials.
    public boolean loginRole2(User user) {
        String query = "SELECT * FROM userDB WHERE userName = ? AND password = ? AND "
                + "newRole2 = TRUE";
        try (PreparedStatement pstmt = connection.prepareStatement(query)) {
            pstmt.setString(1, user.getUserName());
            pstmt.setString(2, user.getPassword());
            ResultSet rs = pstmt.executeQuery();
            return rs.next();
        } catch (SQLException e) {
               e.printStackTrace();
        }
        return false;
    }

    // Validates a viewer user's login credentials.
    public boolean loginViewer(User user) {
        return loginRole2(user);
    }
    
    // curator login validatiotn
    public boolean loginCurator(User user) {
        String query = "SELECT * FROM userDB WHERE userName = ? AND password = ? AND curatorRole = TRUE";
        try (PreparedStatement pstmt = connection.prepareStatement(query)) {
            pstmt.setString(1, user.getUserName());
            pstmt.setString(2, user.getPassword());
            ResultSet rs = pstmt.executeQuery();
            return rs.next();
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }
    
    
    /*******
     * <p> Method: boolean doesUserExist(User user) </p>
     * 
     * <p> Description: Check to see that a user with the specified username is in the table. </p>
     * 
     * @param userName specifies the specific user that we want to determine if it is in the table.
     * 
     * @return true if the specified user is in the table else false.
     * 
     */
    // Checks if a user already exists in the database based on their userName.
    public boolean doesUserExist(String userName) {
        String query = "SELECT COUNT(*) FROM userDB WHERE userName = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(query)) {
            
            pstmt.setString(1, userName);
            ResultSet rs = pstmt.executeQuery();
            
            if (rs.next()) {
                // If the count is greater than 0, the user exists
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false; // If an error occurs, assume user doesn't exist
    }

    
    /*******
     * <p> Method: int getNumberOfRoles(User user) </p>
     * 
     * <p> Description: Determine the number of roles a specified user plays. </p>
     * 
     * @param user specifies the specific user that we want to determine if it is in the table.
     * 
     * @return the number of roles this user plays (0 - 5).
     * 
     */ 
    // Get the number of roles that this user plays
    public int getNumberOfRoles (User user) {
        int numberOfRoles = 0;
        if (user.getAdminRole()) numberOfRoles++;
        if (user.getNewRole1()) numberOfRoles++;
        if (user.getNewRole2()) numberOfRoles++;
        return numberOfRoles;
    } 

    
    /*******
     * <p> Method: String generateInvitationCode(String emailAddress, String role) </p>
     * 
     * <p> Description: Given an email address and a roles, this method establishes and invitation
     * code and adds a record to the InvitationCodes table. When the invitation code is used, the
     * stored email address is used to establish the new user and the record is removed from the
     * table.</p>
     * 
     * @param emailAddress specifies the email address for this new user.
     * 
     * @param role specified the role that this new user will play.
     * 
     * @return the code of six characters so the new user can use it to securely setup an account.
     * 
     */
    // Generates a new invitation code and inserts it into the database.
    public String generateInvitationCode(String emailAddress, String role) {
        String code = UUID.randomUUID().toString().substring(0, 6); // Generate a random 6-character code
        String query = "INSERT INTO InvitationCodes (code, emailaddress, role) VALUES (?, ?, ?)";

        try (PreparedStatement pstmt = connection.prepareStatement(query)) {
            pstmt.setString(1, code);
            pstmt.setString(2, emailAddress);
            pstmt.setString(3, role);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return code;
    }

    
    /*******
     * <p> Method: int getNumberOfInvitations() </p>
     * 
     * <p> Description: Determine the number of outstanding invitations in the table.</p>
     * 
     * @return the number of invitations in the table.
     * 
     */
    // Number of invitations in the database
    public int getNumberOfInvitations() {
        String query = "SELECT COUNT(*) AS count FROM InvitationCodes";
        try {
            ResultSet resultSet = statement.executeQuery(query);
            if (resultSet.next()) {
                return resultSet.getInt("count");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }
    
    
    /*******
     * <p> Method: boolean emailaddressHasBeenUsed(String emailAddress) </p>
     * 
     * <p> Description: Determine if an email address has been user to establish a user.</p>
     * 
     * @param emailAddress is a string that identifies a user in the table
     * 
     * @return true if the email address is in the table, else return false.
     * 
     */
    // Check to see if an email address is already in the database
    public boolean emailaddressHasBeenUsed(String emailAddress) {
        String query = "SELECT COUNT(*) AS count FROM InvitationCodes WHERE emailAddress = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(query)) {
            pstmt.setString(1, emailAddress);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                // Mark the code as used
                return rs.getInt("count")>0;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }
    
    
    /*******
     * <p> Method: String getRoleGivenAnInvitationCode(String code) </p>
     * 
     * <p> Description: Get the role associated with an invitation code.</p>
     * 
     * @param code is the 6 character String invitation code
     * 
     * @return the role for the code or an empty string.
     * 
     */
    // Obtain the roles associated with an invitation code.
    public String getRoleGivenAnInvitationCode(String code) {
        String query = "SELECT * FROM InvitationCodes WHERE code = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(query)) {
            pstmt.setString(1, code);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                return rs.getString("role");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return "";
    }

    
    /*******
     * <p> Method: String getEmailAddressUsingCode (String code ) </p>
     * 
     * <p> Description: Get the email addressed associated with an invitation code.</p>
     * 
     * @param code is the 6 character String invitation code
     * 
     * @return the email address for the code or an empty string.
     * 
     */
    // For a given invitation code, return the associated email address of an empty string
    public String getEmailAddressUsingCode (String code ) {
        String query = "SELECT emailAddress FROM InvitationCodes WHERE code = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(query)) {
            pstmt.setString(1, code);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                return rs.getString("emailAddress");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return "";
    }
    
    
    /*******
     * <p> Method: void removeInvitationAfterUse(String code) </p>
     * 
     * <p> Description: Remove an invitation record once it is used.</p>
     * 
     * @param code is the 6 character String invitation code
     * 
     */
    // Remove an invitation using an email address once the user account has been setup
    public void removeInvitationAfterUse(String code) {
        String query = "SELECT COUNT(*) AS count FROM InvitationCodes WHERE code = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(query)) {
            pstmt.setString(1, code);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                int counter = rs.getInt(1);
                // Only do the remove if the code is still in the invitation table
                if (counter > 0) {
                    query = "DELETE FROM InvitationCodes WHERE code = ?";
                    try (PreparedStatement pstmt2 = connection.prepareStatement(query)) {
                        pstmt2.setString(1, code);
                        pstmt2.executeUpdate();
                    } catch (SQLException e) {
                        e.printStackTrace();
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return;
    }
        
        
        public boolean deleteUser(String username) {
            String query = "SELECT COUNT(*) AS count FROM InvitationCodes WHERE code = ?";
            try (PreparedStatement pstmt = connection.prepareStatement(query)) {
                pstmt.setString(1, username);
                ResultSet rs = pstmt.executeQuery();
                if (rs.next()) {
                    int counter = rs.getInt(1);
                    // Only do the remove if the code is still in the invitation table
                    if (counter > 0) {
                        query = "DELETE FROM users WHERE username = ?";
                        try (PreparedStatement pstmt2 = connection.prepareStatement(query)) {
                            pstmt2.setString(1, username);
                            pstmt2.executeUpdate();
                            return true;
                        } catch (SQLException e) {
                            e.printStackTrace();
                        }
                    }
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }
            return false;
    }
     

/*******
     * <p> Method: String getFirstName(String username) </p>
     * 
     * <p> Description: Get the first name of a user given that user's username.</p>
     * 
     * @param username is the username of the user
     * 
     * @return the first name of a user given that user's username 
     * 
     */
    // Get the First Name
    public String getFirstName(String username) {
        String query = "SELECT firstName FROM userDB WHERE userName = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(query)) {
            pstmt.setString(1, username);
            ResultSet rs = pstmt.executeQuery();
            
            if (rs.next()) {
                return rs.getString("firstName"); // Return the first name if user exists
            }
            
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    /*******
     * <p> Method: void updateFirstName(String username, String firstName) </p>
     * 
     * <p> Description: Update the first name of a user given that user's username and the new
     * first name.</p>
     * 
     * @param username is the username of the user
     * 
     * @param firstName is the new first name for the user
     * 
     */
    // update the first name
    public void updateFirstName(String username, String firstName) {
        String query = "UPDATE userDB SET firstName = ? WHERE username = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(query)) {
            pstmt.setString(1, firstName);
            pstmt.setString(2, username);
            pstmt.executeUpdate();
            currentFirstName = firstName;
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    /*******
     * <p> Method: String getMiddleName(String username) </p>
     * 
     * <p> Description: Get the middle name of a user given that user's username.</p>
     * 
     * @param username is the username of the user
     * 
     * @return the middle name of a user given that user's username 
     * 
     */
    // get the middle name
    public String getMiddleName(String username) {
        String query = "SELECT middleName FROM userDB WHERE userName = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(query)) {
            pstmt.setString(1, username);
            ResultSet rs = pstmt.executeQuery();
            
            if (rs.next()) {
                return rs.getString("middleName"); // Return the middle name if user exists
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    /*******
     * <p> Method: void updateMiddleName(String username, String middleName) </p>
     * 
     * <p> Description: Update the middle name of a user given that user's username and the new
     * middle name.</p>
     * 
     * @param username is the username of the user
     * 
     * @param middleName is the new middle name for the user
     * 
     */
    // update the middle name
    public void updateMiddleName(String username, String middleName) {
        String query = "UPDATE userDB SET middleName = ? WHERE username = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(query)) {
            pstmt.setString(1, middleName);
            pstmt.setString(2, username);
            pstmt.executeUpdate();
            currentMiddleName = middleName;
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    /*******
     * <p> Method: String getLastName(String username) </p>
     * 
     * <p> Description: Get the last name of a user given that user's username.</p>
     * 
     * @param username is the username of the user
     * 
     * @return the last name of a user given that user's username 
     * 
     */
    // get the last name
    public String getLastName(String username) {
        String query = "SELECT lastName FROM userDB WHERE userName = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(query)) {
            pstmt.setString(1, username);
            ResultSet rs = pstmt.executeQuery();
            
            if (rs.next()) {
                return rs.getString("lastName");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    /*******
     * <p> Method: void updateLastName(String username, String lastName) </p>
     * 
     * <p> Description: Update the last name of a user given that user's username and the new
     * last name.</p>
     * 
     * @param username is the username of the user
     * 
     * @param lastName is the new last name for the user
     * 
     */
    // update the last name
    public void updateLastName(String username, String lastName) {
        String query = "UPDATE userDB SET lastName = ? WHERE username = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(query)) {
            pstmt.setString(1, lastName);
            pstmt.setString(2, username);
            pstmt.executeUpdate();
            currentLastName = lastName;
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    /*******
     * <p> Method: String getPreferredFirstName(String username) </p>
     * 
     * <p> Description: Get the preferred first name of a user given that user's username.</p>
     * 
     * @param username is the username of the user
     * 
     * @return the preferred first name of a user given that user's username 
     * 
     */
    // get the preferred first name
    public String getPreferredFirstName(String username) {
        String query = "SELECT preferredFirstName FROM userDB WHERE userName = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(query)) {
            pstmt.setString(1, username);
            ResultSet rs = pstmt.executeQuery();
            
            if (rs.next()) {
                return rs.getString("preferredFirstName"); // Retained column lookup fix from main
            }
            
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    /*******
     * <p> Method: void updatePreferredFirstName(String username, String preferredFirstName) </p>
     * 
     * <p> Description: Update the preferred first name of a user given that user's username and
     * the new preferred first name.</p>
     * 
     * @param username is the username of the user
     * 
     * @param preferredFirstName is the new preferred first name for the user
     * 
     */
    // update the preferred first name of the user
    public void updatePreferredFirstName(String username, String preferredFirstName) {
        String query = "UPDATE userDB SET preferredFirstName = ? WHERE username = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(query)) {
            pstmt.setString(1, preferredFirstName);
            pstmt.setString(2, username);
            pstmt.executeUpdate();
            currentPreferredFirstName = preferredFirstName;
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    /*******
     * <p> Method: String getEmailAddress(String username) </p>
     * 
     * <p> Description: Get the email address of a user given that user's username.</p>
     * 
     * @param username is the username of the user
     * 
     * @return the email address of a user given that user's username 
     * 
     */
    // get the email address
    public String getEmailAddress(String username) {
        String query = "SELECT emailAddress FROM userDB WHERE userName = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(query)) {
            pstmt.setString(1, username);
            ResultSet rs = pstmt.executeQuery();
            
            if (rs.next()) {
                return rs.getString("emailAddress");
            }
            
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    /*******
     * <p> Method: void updateEmailAddress(String username, String emailAddress) </p>
     * 
     * <p> Description: Update the email address of a user given that user's username and
     * the new email address.</p>
     * 
     * @param username is the username of the user
     * 
     * @param emailAddress is the new email address for the user
     * 
     */
    // update the email address
    public void updateEmailAddress(String username, String emailAddress) {
        String query = "UPDATE userDB SET emailAddress = ? WHERE username = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(query)) {
            pstmt.setString(1, emailAddress);
            pstmt.setString(2, username);
            pstmt.executeUpdate();
            currentEmailAddress = emailAddress;
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    /*******
     * <p> Method: void updatePassword(String username, String password) </p>
     * 
     * <p> Description: Update the password of a user given that user's username and
     * the new password.</p>
     * 
     * @param username is the username of the user
     * 
     * @param password is the new password for the user
     * 
     */
    // update the password
    public void updatePassword(String username, String password) {
        String query = "UPDATE userDB SET password = ? WHERE username = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(query)) {
            pstmt.setString(1, password);
            pstmt.setString(2, username);
            pstmt.executeUpdate();
            currentPassword = password;
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    /*******
     * <p> Method: boolean getUserAccountDetails(String username) </p>
     * 
     * <p> Description: Get all the attributes of a user given that user's username.</p>
     * 
     * @param username is the username of the user
     * 
     * @return true if the get is successful, else false
     * 
     */
    // get the attributes for a specified user
    public boolean getUserAccountDetails(String username) {
        String query = "SELECT * FROM userDB WHERE username = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(query)) {
            pstmt.setString(1, username);
            ResultSet rs = pstmt.executeQuery(); 
            if (rs.next()) {
                currentUsername = rs.getString(2);
                currentPassword = rs.getString(3);
                currentFirstName = rs.getString(4);
                currentMiddleName = rs.getString(5);
                currentLastName = rs.getString(6);
                currentPreferredFirstName = rs.getString(7);
                currentEmailAddress = rs.getString(8);
                currentAdminRole = rs.getBoolean(9);
                currentNewRole1 = rs.getBoolean(10);
                currentNewRole2 = rs.getBoolean(11);
                currentCuratorRole = rs.getBoolean("curatorRole");
                return true;
            }
            return false;
        } catch (SQLException e) {
            return false;
        }
    }

    /**
     * Fetches all user accounts from userDB (from main).
     * @return List of User objects containing username, name details, email, and assigned roles.
     */
    public List<User> getAllUsers() {
        List<User> users = new ArrayList<>();
        String query = "SELECT * FROM userDB";
        try (PreparedStatement pstmt = connection.prepareStatement(query)) {
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                User user = new User(
                    rs.getString("username"),
                    rs.getString("password"),
                    rs.getString("firstName"),
                    rs.getString("middleName"),
                    rs.getString("lastName"),
                    rs.getString("preferredFirstName"),
                    rs.getString("emailAddress"),
                    rs.getBoolean("adminRole"),
                    rs.getBoolean("newRole1"),
                    rs.getBoolean("newRole2")
                );
                users.add(user);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return users;
    }

    /**
     * Updates fields (FirstName, LastName, EmailAddress) for a given username (from main).
     */
    public boolean updateUserAccount(String username, String firstName, String lastName, String email) {
        String query = "UPDATE userDB SET firstName = ?, lastName = ?, emailAddress = ? WHERE userName = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(query)) {
            pstmt.setString(1, firstName);
            pstmt.setString(2, lastName);
            pstmt.setString(3, email);
            pstmt.setString(4, username);
            pstmt.executeUpdate();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    /*******
     * <p> Method: boolean updateUserRole(String username, String role, String value) </p>
     * 
     * <p> Description: Update a specified role for a specified user's and set and update all the
     * current user attributes.</p>
     * 
     * @param username is the username of the user
     * 
     * @param role is string that specifies the role to update
     * 
     * @param value is the string that specified TRUE or FALSE for the role
     * 
     * @return true if the update was successful, else false
     * 
     */
    // Update a users role
    public boolean updateUserRole(String username, String role, String value) {
        if (role.compareTo("Admin") == 0) {
            String query = "UPDATE userDB SET adminRole = ? WHERE username = ?";
            try (PreparedStatement pstmt = connection.prepareStatement(query)) {
                pstmt.setString(1, value);
                pstmt.setString(2, username);
                pstmt.executeUpdate();
                if (value.compareTo("true") == 0)
                    currentAdminRole = true;
                else
                    currentAdminRole = false;
                return true;
            } catch (SQLException e) {
                return false;
            }
        }
        if (role.compareTo("Role1") == 0 || role.compareTo("Contributor") == 0) {
            String query = "UPDATE userDB SET newRole1 = ? WHERE username = ?";
            try (PreparedStatement pstmt = connection.prepareStatement(query)) {
                pstmt.setString(1, value);
                pstmt.setString(2, username);
                pstmt.executeUpdate();
                if (value.compareTo("true") == 0)
                    currentNewRole1 = true;
                else
                    currentNewRole1 = false;
                return true;
            } catch (SQLException e) {
                return false;
            }
        }
        if (role.compareTo("Role2") == 0 || role.compareTo("Viewer") == 0) {
            String query = "UPDATE userDB SET newRole2 = ? WHERE username = ?";
            try (PreparedStatement pstmt = connection.prepareStatement(query)) {
                pstmt.setString(1, value);
                pstmt.setString(2, username);
                pstmt.executeUpdate();
                if (value.compareTo("true") == 0)
                    currentNewRole2 = true;
                else
                    currentNewRole2 = false;
                return true;
            } catch (SQLException e) {
                return false;
            }
        }
        if (role.compareTo("Curator") == 0) {
            String query = "UPDATE userDB SET curatorRole = ? WHERE username = ?";
            try (PreparedStatement pstmt = connection.prepareStatement(query)) {
                pstmt.setString(1, value);
                pstmt.setString(2, username);
                pstmt.executeUpdate();
                return true;
            } catch (SQLException e) {
                return false;
            }
        }
        return false;
    }
    
    
    // Attribute getters for current user session
    public String getCurrentUsername() { return currentUsername; }
    public String getCurrentPassword() { return currentPassword; }
    public String getCurrentFirstName() { return currentFirstName; }
    public String getCurrentMiddleName() { return currentMiddleName; }
    public String getCurrentLastName() { return currentLastName; }
    public String getCurrentPreferredFirstName() { return currentPreferredFirstName; }
    public String getCurrentEmailAddress() { return currentEmailAddress; }
    public boolean getCurrentAdminRole() { return currentAdminRole; }
    public boolean getCurrentNewRole1() { return currentNewRole1; }
    public boolean getCurrentContributorRole() { return currentNewRole1; }
    public boolean getCurrentNewRole2() { return currentNewRole2; }
    public boolean getCurrentViewerRole() { return currentNewRole2; }
    public boolean getCurrentCuratorRole() { return currentCuratorRole; }
    
    /**
     * Exposes the active JDBC connection for specialized DAOs such as DatabaseCurationDAO.
     * 
     * @return the active java.sql.Connection instance
     */
    public Connection getConnection() {
        return this.connection;
    }
    
    
    /**
     * UPDATE CURATOR AI FIELDS: Updates search tags and refined content for a lesson.
     */
    public boolean updateLessonCuratorAIFields(int id, String searchTags, String refinedContent) throws SQLException {
        String sql = "UPDATE lessonsLearned SET searchTags = ?, refinedContent = ? WHERE id = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, searchTags != null ? searchTags.trim() : "");
            pstmt.setString(2, refinedContent != null ? refinedContent.trim() : "");
            pstmt.setInt(3, id);
            return pstmt.executeUpdate() > 0;
        }
    }

    /*******
     * <p> Method: boolean setOneTimePassword(String username, String otp) </p>
     * 
     * <p> Description: Saves a temporary one-time password for a user and sets isOtpActive to true.</p>
     * 
     * @param username specifies the target user
     * @param otp specifies the one-time password
     * @return true if successful, else false
     */
    public boolean setOneTimePassword(String username, String otp) {
        String query = "UPDATE userDB SET oneTimePassword = ?, isOtpActive = TRUE WHERE userName = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(query)) {
            pstmt.setString(1, otp);
            pstmt.setString(2, username);
            int rowsAffected = pstmt.executeUpdate();
            return rowsAffected > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    /*******
     * <p> Method: boolean isOtpActive(String username) </p>
     * 
     * <p> Description: Checks if an OTP reset state is currently active for the target user.</p>
     * 
     * @param username specifies the user to check
     * @return true if active, else false
     */
    public boolean isOtpActive(String username) {
        String query = "SELECT isOtpActive FROM userDB WHERE userName = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(query)) {
            pstmt.setString(1, username);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                return rs.getBoolean("isOtpActive");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    /*******
     * <p> Method: boolean validateOTPLogin(String username, String enteredPassword) </p>
     * 
     * <p> Description: Verifies if user credentials match an active One-Time Password.</p>
     * 
     * @param username specifies the username
     * @param enteredPassword specifies the OTP candidate
     * @return true if valid active OTP login, else false
     */
    public boolean validateOTPLogin(String username, String enteredPassword) {
        String query = "SELECT * FROM userDB WHERE userName = ? AND oneTimePassword = ? AND isOtpActive = TRUE";
        try (PreparedStatement pstmt = connection.prepareStatement(query)) {
            pstmt.setString(1, username);
            pstmt.setString(2, enteredPassword);
            ResultSet rs = pstmt.executeQuery();
            return rs.next();
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    /*******
     * <p> Method: boolean resetPasswordWithOTP(String username, String newPassword) </p>
     * 
     * <p> Description: Resets password, clears the active OTP, and disables OTP status.</p>
     * 
     * @param username specifies the target user
     * @param newPassword specifies the user's updated password
     * @return true if successful, else false
     */
    public boolean resetPasswordWithOTP(String username, String newPassword) {
        String query = "UPDATE userDB SET password = ?, oneTimePassword = NULL, isOtpActive = FALSE WHERE userName = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(query)) {
            pstmt.setString(1, newPassword);
            pstmt.setString(2, username);
            int rowsAffected = pstmt.executeUpdate();
            return rowsAffected > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    /*******
     * <p> Method: Debugging method</p>
     * 
     * <p> Description: Debugging method that dumps the database to the console.</p>
     * 
     * @throws SQLException if there is an issue accessing the database.
     * 
     */
    // Dumps the database.
    public void dump() throws SQLException {
        String query = "SELECT * FROM userDB";
        ResultSet resultSet = statement.executeQuery(query);
        ResultSetMetaData meta = resultSet.getMetaData();
        while (resultSet.next()) {
            for (int i = 0; i < meta.getColumnCount(); i++) {
                System.out.println(
                meta.getColumnLabel(i + 1) + ": " +
                        resultSet.getString(i + 1));
            }
            System.out.println();
        }
        resultSet.close();
    }

    /*******
     * <p> Method: void closeConnection()</p>
     * 
     * <p> Description: Closes the database statement and connection.</p>
     * 
     */
    // Closes the database statement and connection.
    public void closeConnection() {
        try{ 
            if(statement!=null) statement.close(); 
        } catch(SQLException se2) { 
            se2.printStackTrace();
        } 
        try { 
            if(connection!=null) connection.close(); 
        } catch(SQLException se){ 
            se.printStackTrace(); 
        } 
    }
//}

//=========================================================================
// HW2: LESSONS LEARNED CRUD OPERATIONS
// =========================================================================

/**
 * CREATE: Inserts a new validated LessonLearned into the persistent H2 database.
 * 
 * @param lesson The lesson entity to insert
 * @return The auto-generated database primary key ID, or -1 if insertion fails
 * @throws SQLException on database connectivity or query errors
 */
public int createLesson(entityClasses.LessonLearned lesson) throws SQLException {
    if (lesson == null) {
        return -1;
    }

    String sql = "INSERT INTO lessonsLearned (title, description, author, category, createdAt) "
               + "VALUES (?, ?, ?, ?, ?)";

    try (PreparedStatement pstmt = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
        pstmt.setString(1, lesson.getTitle().trim());
        pstmt.setString(2, lesson.getDescription().trim());
        pstmt.setString(3, lesson.getAuthor().trim());
        pstmt.setString(4, lesson.getCategory().trim());
        pstmt.setLong(5, System.currentTimeMillis());

        int affectedRows = pstmt.executeUpdate();
        if (affectedRows == 0) {
            return -1;
        }

        try (ResultSet generatedKeys = pstmt.getGeneratedKeys()) {
            if (generatedKeys.next()) {
                int generatedId = generatedKeys.getInt(1);
                lesson.setId(generatedId);
                return generatedId;
            }
        }
    }
    return -1;
}

/**
 * READ (ALL): Retrieves all stored lessons learned ordered by ID descending.
 * 
 * @return List of all stored LessonLearned objects
 * @throws SQLException on query execution error
 */
private static final String LESSON_SELECT_COLUMNS =
    "id, title, description, author, category, createdAt, "
    + "experienceDetails, timeSpentMinutes, teamEffort, "
    + "isLocked, isTitleLocked, isDescriptionLocked, isCategoryLocked, isExperienceLocked, "
    + "lockReason, lockedBy";

private entityClasses.LessonLearned mapLessonFromResultSet(ResultSet rs) throws SQLException {
    entityClasses.LessonLearned lesson = new entityClasses.LessonLearned(
        rs.getInt("id"),
        rs.getString("title"),
        rs.getString("description"),
        rs.getString("author"),
        rs.getString("category"),
        rs.getLong("createdAt")
    );
    lesson.setExperienceDetails(rs.getString("experienceDetails"));
    lesson.setTimeSpentMinutes(rs.getInt("timeSpentMinutes"));
    lesson.setTeamEffort(rs.getString("teamEffort"));
    lesson.setLocked(rs.getBoolean("isLocked"));
    lesson.setTitleLocked(rs.getBoolean("isTitleLocked"));
    lesson.setDescriptionLocked(rs.getBoolean("isDescriptionLocked"));
    lesson.setCategoryLocked(rs.getBoolean("isCategoryLocked"));
    lesson.setExperienceLocked(rs.getBoolean("isExperienceLocked"));
    lesson.setLockReason(rs.getString("lockReason"));
    lesson.setLockedBy(rs.getString("lockedBy"));
    return lesson;
}

/**
 * READ (BY ID): Retrieves a single LessonLearned record by primary key ID.
 * 
 * @param id Primary key ID of the lesson
 * @return Matching LessonLearned entity, or null if not found
 * @throws SQLException on query execution error
 */
public entityClasses.LessonLearned getLessonById(int id) throws SQLException {
    String sql = "SELECT " + LESSON_SELECT_COLUMNS + " FROM lessonsLearned WHERE id = ?";
    try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
        pstmt.setInt(1, id);
        try (ResultSet rs = pstmt.executeQuery()) {
            if (rs.next()) {
                return mapLessonFromResultSet(rs);
            }
        }
    }
    return null;
}

public List<entityClasses.LessonLearned> getAllLessons() throws SQLException {
    List<entityClasses.LessonLearned> list = new ArrayList<>();
    String sql = "SELECT " + LESSON_SELECT_COLUMNS + " FROM lessonsLearned ORDER BY id DESC";

    try (PreparedStatement pstmt = connection.prepareStatement(sql);
         ResultSet rs = pstmt.executeQuery()) {
        while (rs.next()) {
            list.add(mapLessonFromResultSet(rs));
        }
    }
    return list;
}

/**
 * READ (SUBSET): Filters lessons by keyword and optional category (Supports arbitrary subset).
 * 
 * @param keyword  Search term matched against title or description (case-insensitive)
 * @param category Exact category match, or null/empty/"All" for any category
 * @return Arbitrary subset list matching the query criteria (can be empty)
 * @throws SQLException on query execution error
 */
public List<entityClasses.LessonLearned> searchLessons(String keyword, String category) throws SQLException {
    List<entityClasses.LessonLearned> subset = new ArrayList<>();
    StringBuilder sql = new StringBuilder(
        "SELECT " + LESSON_SELECT_COLUMNS + " FROM lessonsLearned WHERE 1=1"
    );

    boolean hasKeyword = (keyword != null && !keyword.trim().isEmpty());
    boolean hasCategory = (category != null && !category.trim().isEmpty() && !category.equalsIgnoreCase("All"));

    if (hasKeyword) {
        sql.append(" AND (LOWER(title) LIKE ? OR LOWER(description) LIKE ?)");
    }
    if (hasCategory) {
        sql.append(" AND category = ?");
    }
    sql.append(" ORDER BY id DESC");

    try (PreparedStatement pstmt = connection.prepareStatement(sql.toString())) {
        int paramIdx = 1;
        if (hasKeyword) {
            String searchPattern = "%" + keyword.trim().toLowerCase() + "%";
            pstmt.setString(paramIdx++, searchPattern);
            pstmt.setString(paramIdx++, searchPattern);
        }
        if (hasCategory) {
            pstmt.setString(paramIdx++, category.trim());
        }

        try (ResultSet rs = pstmt.executeQuery()) {
            while (rs.next()) {
                subset.add(mapLessonFromResultSet(rs));
            }
        }
    }
    return subset;
}

/**
 * UPDATE: Updates the title, description, and category of an existing lesson by ID,
 * enforcing Epic 5 full-lesson and field-level locks before committing SQL changes.
 * 
 * @param id          The primary key of the record to update
 * @param title       New title (4-64 characters)
 * @param description New description (10-1000 characters)
 * @param category    New category
 * @return true if row was successfully updated, false if missing or blocked by a lock
 * @throws SQLException on database update error
 */
public boolean updateLesson(int id, String title, String description, String category) throws SQLException {
    entityClasses.LessonLearned existing = getLessonById(id);
    if (existing == null || existing.isLocked()) {
        return false;
    }
    String trimmedTitle = title != null ? title.trim() : "";
    String trimmedDesc = description != null ? description.trim() : "";
    String trimmedCat = category != null ? category.trim() : "";

    // Enforce field-level locks at the persistence layer so direct callers cannot bypass UI controls
    if (existing.isTitleLocked() && !trimmedTitle.equals(existing.getTitle())) {
        return false;
    }
    if (existing.isDescriptionLocked() && !trimmedDesc.equals(existing.getDescription())) {
        return false;
    }
    if (existing.isCategoryLocked() && !trimmedCat.equals(existing.getCategory())) {
        return false;
    }

    String sql = "UPDATE lessonsLearned SET title = ?, description = ?, category = ? WHERE id = ?";

    try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
        pstmt.setString(1, trimmedTitle);
        pstmt.setString(2, trimmedDesc);
        pstmt.setString(3, trimmedCat);
        pstmt.setInt(4, id);

        int rowsAffected = pstmt.executeUpdate();
        return rowsAffected > 0;
    }
}

/**
 * DELETE: Permanently removes a lesson learned record by unique primary key ID,
 * blocking deletion whenever the full lesson or any field is locked (Epic 5 US-S5.2).
 * 
 * @param id The unique record ID to delete
 * @return true if deleted, false if record does not exist or is locked
 * @throws SQLException on database deletion error
 */
public boolean deleteLesson(int id) throws SQLException {
    entityClasses.LessonLearned existing = getLessonById(id);
    if (existing == null || !existing.canDelete()) {
        return false;
    }

    String sql = "DELETE FROM lessonsLearned WHERE id = ?";

    try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
        pstmt.setInt(1, id);
        int rowsAffected = pstmt.executeUpdate();
        return rowsAffected > 0;
    }
}
    
/**
 * READ (BY AUTHOR): Retrieves all lessons created by a specific contributor username.
 * 
 * @param author The username of the contributor
 * @return List of LessonLearned objects created by the specified author
 * @throws SQLException on query execution error
 */
public List<entityClasses.LessonLearned> getLessonsByAuthor(String author) throws SQLException {
    List<entityClasses.LessonLearned> list = new ArrayList<>();
    String sql = "SELECT " + LESSON_SELECT_COLUMNS + " FROM lessonsLearned WHERE author = ? ORDER BY id DESC";

    try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
        pstmt.setString(1, author.trim());
        try (ResultSet rs = pstmt.executeQuery()) {
            while (rs.next()) {
                list.add(mapLessonFromResultSet(rs));
            }
        }
    }
    return list;
}

/**
 * UPDATE EXPERIENCE & LOCKS: Updates experience info for an existing lesson if unlocked.
 * 
 * @param id The primary key ID of the lesson
 * @param experienceDetails Experience notes
 * @param timeSpentMinutes Time spent in minutes
 * @param teamEffort Team effort breakdown
 * @return true if successfully updated, false if missing or locked
 * @throws SQLException on database update error
 */
public boolean updateLessonExperienceAndLocks(int id, String experienceDetails, int timeSpentMinutes, String teamEffort) throws SQLException {
    entityClasses.LessonLearned existing = getLessonById(id);
    if (existing == null || existing.isLocked() || existing.isExperienceLocked()) {
        return false;
    }

    String sql = "UPDATE lessonsLearned SET experienceDetails = ?, timeSpentMinutes = ?, teamEffort = ? WHERE id = ?";

    try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
        pstmt.setString(1, experienceDetails != null ? experienceDetails.trim() : "");
        pstmt.setInt(2, timeSpentMinutes);
        pstmt.setString(3, teamEffort != null ? teamEffort.trim() : "");
        pstmt.setInt(4, id);

        int rowsAffected = pstmt.executeUpdate();
        return rowsAffected > 0;
    }
}

/**
 * CURATOR LOCK (FULL LESSON): Persists full-lesson lock status, reason, and curator username (US-S5.1).
 * 
 * @param id primary key ID of the lesson
 * @param locked true to lock the full lesson, false to unlock
 * @param reason optional lock reason
 * @param curatorName username of the curator applying the lock
 * @return true if updated, false if record not found
 * @throws SQLException on database update error
 */
public boolean updateFullLessonLock(int id, boolean locked, String reason, String curatorName) throws SQLException {
    entityClasses.LessonLearned existing = getLessonById(id);
    if (existing == null) {
        return false;
    }
    existing.applyFullLock(locked, reason, curatorName);
    return persistLockState(existing);
}

/**
 * CURATOR LOCK (FIELD LEVEL): Persists a field-level lock status, reason, and curator username (US-S5.1).
 * 
 * @param id primary key ID of the lesson
 * @param fieldName logical field name ("title", "description", "category", "experience")
 * @param locked true to lock the field, false to unlock
 * @param reason optional lock reason
 * @param curatorName username of the curator applying the lock
 * @return true if record found and fieldName valid, false otherwise
 * @throws SQLException on database update error
 */
public boolean updateFieldLock(int id, String fieldName, boolean locked, String reason, String curatorName) throws SQLException {
    entityClasses.LessonLearned existing = getLessonById(id);
    if (existing == null || !existing.applyFieldLock(fieldName, locked, reason, curatorName)) {
        return false;
    }
    return persistLockState(existing);
}

private boolean persistLockState(entityClasses.LessonLearned lesson) throws SQLException {
    String sql = "UPDATE lessonsLearned SET isLocked = ?, isTitleLocked = ?, isDescriptionLocked = ?, "
               + "isCategoryLocked = ?, isExperienceLocked = ?, lockReason = ?, lockedBy = ? WHERE id = ?";
    try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
        pstmt.setBoolean(1, lesson.isLocked());
        pstmt.setBoolean(2, lesson.isTitleLocked());
        pstmt.setBoolean(3, lesson.isDescriptionLocked());
        pstmt.setBoolean(4, lesson.isCategoryLocked());
        pstmt.setBoolean(5, lesson.isExperienceLocked());
        pstmt.setString(6, lesson.getLockReason());
        pstmt.setString(7, lesson.getLockedBy());
        pstmt.setInt(8, lesson.getId());
        return pstmt.executeUpdate() > 0;
    }
}

//=========================================================================
//EPIC 3 & 4: MERGED EFFORT STATISTICS OPERATIONS
//=========================================================================

public int saveMergedStats(entityClasses.MergedEffortStats stats) throws SQLException {
 if (stats == null) {
     return -1;
 }
 String insertSql = "INSERT INTO mergedStatistics ("
         + "parentLessonId, category, sourceLessonIds, instanceCount, "
         + "meanMinutes, medianMinutes, minMinutes, maxMinutes, "
         + "combinedEffortSummary, internalAssessmentNote, "
         + "isVisibleToContributor, createdByCurator, createdAt"
         + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

 try (PreparedStatement pstmt = connection.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
     pstmt.setInt(1, stats.getParentLessonId());
     pstmt.setString(2, stats.getCategory());
     pstmt.setString(3, stats.getSourceLessonIds());
     pstmt.setInt(4, stats.getInstanceCount());
     pstmt.setDouble(5, stats.getMeanMinutes());
     pstmt.setDouble(6, stats.getMedianMinutes());
     pstmt.setInt(7, stats.getMinMinutes());
     pstmt.setInt(8, stats.getMaxMinutes());
     pstmt.setString(9, stats.getCombinedEffortSummary());
     pstmt.setString(10, stats.getInternalAssessmentNote());
     pstmt.setBoolean(11, stats.isVisibleToContributor());
     pstmt.setString(12, stats.getCreatedByCurator());
     pstmt.setLong(13, stats.getCreatedAt());

     int affected = pstmt.executeUpdate();
     if (affected > 0) {
         try (ResultSet keys = pstmt.getGeneratedKeys()) {
             if (keys.next()) {
                 int generatedId = keys.getInt(1);
                 stats.setId(generatedId);
                 return generatedId;
             }
         }
     }
 }
 return -1;
}

public List<entityClasses.MergedEffortStats> getAllMergedStats() throws SQLException {
 List<entityClasses.MergedEffortStats> results = new ArrayList<>();
 String querySql = "SELECT * FROM mergedStatistics ORDER BY id DESC";

 try (PreparedStatement pstmt = connection.prepareStatement(querySql);
      ResultSet rs = pstmt.executeQuery()) {
     while (rs.next()) {
         results.add(mapMergedStatsRow(rs, true));
     }
 }
 return results;
}

public List<entityClasses.MergedEffortStats> getVisibleStatsForContributor(int parentLessonId) throws SQLException {
 List<entityClasses.MergedEffortStats> results = new ArrayList<>();
 String querySql = (parentLessonId > 0)
         ? "SELECT id, parentLessonId, category, instanceCount, meanMinutes, medianMinutes, "
             + "minMinutes, maxMinutes, combinedEffortSummary, isVisibleToContributor, createdAt "
             + "FROM mergedStatistics WHERE isVisibleToContributor = TRUE "
             + "AND (parentLessonId = ? OR parentLessonId = 0) ORDER BY id DESC"
         : "SELECT id, parentLessonId, category, instanceCount, meanMinutes, medianMinutes, "
             + "minMinutes, maxMinutes, combinedEffortSummary, isVisibleToContributor, createdAt "
             + "FROM mergedStatistics WHERE isVisibleToContributor = TRUE ORDER BY id DESC";

 try (PreparedStatement pstmt = connection.prepareStatement(querySql)) {
     if (parentLessonId > 0) {
         pstmt.setInt(1, parentLessonId);
     }
     try (ResultSet rs = pstmt.executeQuery()) {
         while (rs.next()) {
             results.add(mapMergedStatsRow(rs, false));
         }
     }
 }
 return results;
}

public java.util.Optional<entityClasses.MergedEffortStats> findMergedStatsById(int statsId) throws SQLException {
 if (statsId <= 0) {
     return java.util.Optional.empty();
 }
 String querySql = "SELECT * FROM mergedStatistics WHERE id = ?";
 try (PreparedStatement pstmt = connection.prepareStatement(querySql)) {
     pstmt.setInt(1, statsId);
     try (ResultSet rs = pstmt.executeQuery()) {
         if (rs.next()) {
             return java.util.Optional.of(mapMergedStatsRow(rs, true));
         }
     }
 }
 return java.util.Optional.empty();
}

public boolean updateStatsVisibility(int statsId, boolean visibleToContributor) throws SQLException {
 if (statsId <= 0) {
     return false;
 }
 String updateSql = "UPDATE mergedStatistics SET isVisibleToContributor = ? WHERE id = ?";
 try (PreparedStatement pstmt = connection.prepareStatement(updateSql)) {
     pstmt.setBoolean(1, visibleToContributor);
     pstmt.setInt(2, statsId);
     return pstmt.executeUpdate() > 0;
 }
}

public boolean deleteMergedStats(int statsId) throws SQLException {
 if (statsId <= 0) {
     return false;
 }
 String deleteSql = "DELETE FROM mergedStatistics WHERE id = ?";
 try (PreparedStatement pstmt = connection.prepareStatement(deleteSql)) {
     pstmt.setInt(1, statsId);
     return pstmt.executeUpdate() > 0;
 }
}

private entityClasses.MergedEffortStats mapMergedStatsRow(ResultSet rs, boolean includeStaffFields) throws SQLException {
 return new entityClasses.MergedEffortStats(
         rs.getInt("id"),
         rs.getInt("parentLessonId"),
         rs.getString("category"),
         includeStaffFields ? rs.getString("sourceLessonIds") : "[Anonymized]",
         rs.getInt("instanceCount"),
         rs.getDouble("meanMinutes"),
         rs.getDouble("medianMinutes"),
         rs.getInt("minMinutes"),
         rs.getInt("maxMinutes"),
         rs.getString("combinedEffortSummary"),
         includeStaffFields ? rs.getString("internalAssessmentNote") : "",
         rs.getBoolean("isVisibleToContributor"),
         includeStaffFields ? rs.getString("createdByCurator") : "Curator",
         rs.getLong("createdAt")
 );
}
}
