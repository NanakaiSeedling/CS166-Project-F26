/*
 * Template JAVA User Interface
 * =============================
 *
 * Database Management Systems
 * Department of Computer Science &amp; Engineering
 * University of California - Riverside
 *
 * Target DBMS: 'Postgres'
 *
 */


import java.sql.DriverManager;
import java.sql.Connection;
import java.sql.Statement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.io.File;
import java.io.FileReader;
import java.io.BufferedReader;
import java.io.InputStreamReader;

/**
 * This class defines a simple embedded SQL utility class that is designed to
 * work with PostgreSQL JDBC drivers.
 *
 */
public class EmbeddedSQL {

   // reference to physical database connection.
   private Connection _connection = null;

   // handling the keyboard inputs through a BufferedReader
   // This variable can be global for convenience.
   static BufferedReader in = new BufferedReader(
                                new InputStreamReader(System.in));

   /**
    * Creates a new instance of EmbeddedSQL
    *
    * @param hostname the MySQL or PostgreSQL server hostname
    * @param database the name of the database
    * @param username the user name used to login to the database
    * @param password the user login password
    * @throws java.sql.SQLException when failed to make a connection.
    */
   public EmbeddedSQL (String dbname, String dbport, String user, String passwd) throws SQLException {

      System.out.print("Connecting to database...");
      try{
         // constructs the connection URL
         String url = "jdbc:postgresql://localhost:" + dbport + "/" + dbname;
         System.out.println ("Connection URL: " + url + "\n");

         // obtain a physical connection
         this._connection = DriverManager.getConnection(url, user, passwd);
         System.out.println("Done");
      }catch (Exception e){
         System.err.println("Error - Unable to Connect to Database: " + e.getMessage() );
         System.out.println("Make sure you started postgres on this machine");
         System.exit(-1);
      }//end catch
   }//end EmbeddedSQL

   /**
    * Method to execute an update SQL statement.  Update SQL instructions
    * includes CREATE, INSERT, UPDATE, DELETE, and DROP.
    *
    * @param sql the input SQL string
    * @throws java.sql.SQLException when update failed
    */
   public int executeUpdate (String sql) throws SQLException {
      // creates a statement object
      Statement stmt = this._connection.createStatement ();

      // issues the update instruction
      int rowCount = stmt.executeUpdate (sql);

      // close the instruction
      stmt.close ();

      return rowCount; 
   }//end executeUpdate

   /**
    * Method to execute an input query SQL instruction (i.e. SELECT).  This
    * method issues the query to the DBMS and outputs the results to
    * standard out.
    *
    * @param query the input query string
    * @return the number of rows returned
    * @throws java.sql.SQLException when failed to execute the query
    */

   public int executeQuery(String query) throws SQLException {
      Statement stmt = this._connection.createStatement();
      ResultSet rs = stmt.executeQuery(query);

      ResultSetMetaData rsmd = rs.getMetaData();
      int numCol = rsmd.getColumnCount();
      int rowCount = 0;

      // Store all query results
      java.util.ArrayList<String[]> rows = new java.util.ArrayList<>();

      // Initialize column widths using column names
      int[] colWidths = new int[numCol];

      for (int i = 1; i <= numCol; i++) {
         colWidths[i - 1] = rsmd.getColumnName(i).length();
      }

      // Read results and calculate column widths
      while (rs.next()) {
         String[] row = new String[numCol];

         for (int i = 1; i <= numCol; i++) {
               row[i - 1] = rs.getString(i);

               if (row[i - 1] == null) {
                  row[i - 1] = "NULL";
               }

               colWidths[i - 1] = Math.max(
                  colWidths[i - 1],
                  row[i - 1].length()
               );
         }

         rows.add(row);
         rowCount++;
      }

      // Print column headers
      for (int i = 1; i <= numCol; i++) {
         System.out.printf(
               "%-" + (colWidths[i - 1] + 3) + "s",
               rsmd.getColumnName(i)
         );
      }
      System.out.println();

      // Print separator line
      for (int i = 0; i < numCol; i++) {
         for (int j = 0; j < colWidths[i] + 3; j++) {
            System.out.print("-");
         }
      }
      System.out.println();

      // Print query results
      for (String[] row : rows) {
         for (int i = 0; i < numCol; i++) {
               System.out.printf(
                  "%-" + (colWidths[i] + 3) + "s",
                  row[i]
               );
         }
         System.out.println();
      }

      stmt.close();
      return rowCount;
   }

   public int executeMessageQuery(String query) throws SQLException {
      Statement stmt = this._connection.createStatement();
      ResultSet rs = stmt.executeQuery(query);

      int rowCount = 0;

      while (rs.next()) {
         System.out.println(rs.getString(1));
         rowCount++;
      }

      rs.close();
      stmt.close();

      return rowCount;
   }


   /**
    * Method to close the physical connection if it is open.
    */
   public void cleanup(){
      try{
         if (this._connection != null){
            this._connection.close ();
         }//end if
      }catch (SQLException e){
         // ignored.
      }//end try
   }//end cleanup

}//end EmbeddedSQL
