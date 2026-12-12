import java.io.*;

public class PlayerQuery {
    
    static BufferedReader in = new BufferedReader(new InputStreamReader(System.in));

    public static void PlayerQuery(EmbeddedSQL esql) {
        boolean keepon = true;

      while (keepon) {
         PlayerInventoryQuery.DisplayInventory(esql);
         System.out.println("\nPLAYER MENU");
         System.out.println("-----------");
         System.out.println("1. Add Player");
         System.out.println("2. Update Player Username");
         System.out.println("3. Remove Player");
         System.out.println("9. < EXIT");

         switch (readChoice()) {
               case 1: AddPlayer(esql); break;
               case 2: UpdatePlayer(esql); break; 
               case 3: RemovePlayer(esql); break;
               case 9: keepon = false; break;
               default: System.out.println("Unrecognized choice!"); break; 
         }
      }
   }

   public static void AddPlayer(EmbeddedSQL esql){
      try{
         System.out.print("\tEnter username: ");
         String username = in.readLine();

         String query =
            "INSERT INTO player (username) " +
            "VALUES ('" + username + "') " +
            "ON CONFLICT (username) " +
            "DO UPDATE SET is_active = TRUE " +
            "WHERE player.is_active = FALSE";

         int rowCount = esql.executeUpdate(query);

         if(rowCount > 0){
            System.out.println("\nPlayer added successfully");
         }
         else{
            System.out.println("\nERROR: This player already exists");
         }

      }catch(Exception e){
         System.err.println(e.getMessage());
      }
   }

   public static void UpdatePlayer(EmbeddedSQL esql){
      try{
         System.out.print("\tEnter current username: ");
         String oldName = in.readLine();

         System.out.print("\tEnter new username: ");
         String newName = in.readLine();

         String query =
            "UPDATE player " +
            "SET username = '" + newName + "' " +
            "WHERE username = '" + oldName + "' " +
            "AND is_active = TRUE";

         esql.executeUpdate(query);

         System.out.println("\nUsername updated successfully");

      }catch(Exception e){
         System.err.println(e.getMessage());
      }
   }

   public static void RemovePlayer(EmbeddedSQL esql) {
      try {
         System.out.print("\tEnter username to remove: ");
         String username = in.readLine();
         username = username.replace("'", "''");

         String query =
               "UPDATE player " +
               "SET is_active = FALSE " +
               "WHERE username = '" + username + "' " +
               "AND is_active = TRUE";

         int rowCount = esql.executeUpdate(query);

         if (rowCount > 0) {
               System.out.println("\nPlayer removed successfully");
         } else {
               System.out.println("\nERROR: Player does not exist or is already inactive");
         }

      } catch (Exception e) {
         System.err.println(e.getMessage());
      }
   }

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
}