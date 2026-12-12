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

public class Main {

    static BufferedReader in = new BufferedReader(new InputStreamReader(System.in));
    public static void main(String[] args) {

        if (args.length != 3) {
            System.err.println(
                "Usage: " +
                "java [-classpath <classpath>] " +
                "Main <dbname> <port> <user>");
            return;
        }

        Greeting();

        EmbeddedSQL esql = null;

        try {

            // Load PostgreSQL JDBC driver
            Class.forName("org.postgresql.Driver").newInstance();

            // Connect to database
            String dbname = args[0];
            String dbport = args[1];
            String user = args[2];

            esql = new EmbeddedSQL(dbname, dbport, user, "");

            boolean keepon = true;

            while (keepon) {

                System.out.println("\nMAIN MENU");
                System.out.println("---------");
                System.out.println("1. PLAYERS");
                System.out.println("2. ITEMS");
                System.out.println("3. GEMS");
                System.out.println("9. < EXIT");

                switch (readChoice()) {
                    case 1: PlayerQuery.PlayerQuery(esql); break;
                    case 2: ItemQuery.ItemQuery(esql); break; 
                    case 3: GemQuery.GemQuery(esql); break; 
                    case 9: keepon = false; break; 
                    default: System.out.println("Unrecognized choice!"); break; 
                }
            }

        }
        catch (Exception e) {
            System.err.println(e.getMessage());
        }
        finally {

            // Close database connection
            try {
                if (esql != null) {
                    System.out.print("Disconnecting from database...");
                    esql.cleanup();
                    System.out.println("Done\n\nBye !");
                }
            }
            catch (Exception e) {
                // ignored
            }
        }

    }//end main

    public static void Greeting() {
        System.out.println(
            "\n\n*******************************************************\n" +
            "              WARLORDS 2 ITEM DATABASE                         \n" +
            "*******************************************************\n");
    }//end Greeting

   public static int readChoice() {
      int input;
      // returns only if a correct value is given.
      do {
         System.out.print("Please make your choice: ");
         try { // read the integer, parse it and break.
            input = Integer.parseInt(in.readLine());
            break;
         }catch (Exception e) {
            System.out.println("Your input is invalid!");
            continue;
         }//end try
      }while (true);
      return input;
   }//end readChoice

}//end Main

