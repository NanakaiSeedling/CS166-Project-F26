import java.io.*;

public class ItemQuery {

   static BufferedReader in = new BufferedReader(new InputStreamReader(System.in));

   public static void ItemQuery(EmbeddedSQL esql) {
      boolean keepon = true;

      while (keepon) {
         PlayerInventoryQuery.DisplayInventory(esql);
         System.out.println("\nITEM MENU");
         System.out.println("-----------");
         System.out.println("1. Display Player Items");
         System.out.println("2. Display Item Stats");
         System.out.println("3. Generate Random Item(s) to Player");
         System.out.println("4. Remove Item");
         System.out.println("5. Find Item Slot with Highest Stat by Player");
         System.out.println("6. Find Item with Lowest Stat Across Players"); 
         System.out.println("7. Find Item with Highest Stat Across Players");
         System.out.println("8. Find Item with 4 Specified Stats Across Players"); 
         System.out.println("9. < EXIT");

         switch (readChoice()) {
               case 1: DisplayPlayerItems(esql); break;
               case 2: DisplayItemStats(esql); break; 
               case 3: GenerateRandomItems(esql); break; 
               case 4: RemoveItem(esql); break;
               case 5: FindHighestItemByStat(esql); break; 
               case 6: DisplayLowestItems(esql); break; 
               case 7: DisplayTopItems(esql); break; 
               case 8: FindItemsWithFourStats(esql); break; 
               case 9: keepon = false; break;
               default: System.out.println("Unrecognized choice!"); break; 
         }
      }
   }

   public static void DisplayPlayerItems(EmbeddedSQL esql) {
      try {
         System.out.print("Enter player username: ");
         String username = in.readLine();
         username = username.replace("'", "''");

         String query =
               "SELECT pi.instance_id, i.name AS item_name, i.slot, i.tier " +
               "FROM player p " +
               "JOIN player_item pi ON p.player_id = pi.player_id " +
               "JOIN item i ON pi.item_id = i.item_id " +
               "WHERE LOWER(p.username) = LOWER('" + username + "') " +
               "AND p.is_active = TRUE " +
               "ORDER BY i.name, i.slot";

         int rowCount = esql.executeQuery(query);

         if (rowCount == 0) {
               System.out.println("\nNo items found for that player. Please check spelling of username.");
         }

      } catch (Exception e) {
         System.err.println("\nERROR: Error displaying player items: " + e.getMessage());
      }
   }

   public static void DisplayItemStats(EmbeddedSQL esql) {
      try {
         System.out.print("Enter item instance ID: ");
         long instanceID = Long.parseLong(in.readLine());

         String query =
               "SELECT p.username, pi.instance_id, " +
               "i.name AS item_name, i.slot, i.tier, " +
               "s.name AS stat_name, ist.stat_value, ist.stat_type " +
               "FROM player_item pi " +
               "JOIN player p ON pi.player_id = p.player_id " +
               "JOIN item i ON pi.item_id = i.item_id " +
               "JOIN item_stats ist ON pi.player_item_id = ist.player_item_id " +
               "JOIN stat s ON ist.stat_id = s.stat_id " +
               "WHERE pi.instance_id = " + instanceID + " " +
               "ORDER BY p.username, pi.instance_id, s.name";

         int rowCount = esql.executeQuery(query);

         if (rowCount == 0) {
               System.out.println("\nNo item or stats found for that instance ID.");
         }

      } catch (Exception e) {
         System.err.println("\nERROR: Error displaying item stats: " + e.getMessage());
      }
   }

   public static void GenerateRandomItems(EmbeddedSQL esql) {
      try {
         System.out.print("\nEnter player username: ");
         String username = in.readLine();
         username = username.replace("'", "''");

         // Check whether the player exists and is active
         String checkPlayer =
               "SELECT player_id FROM player " +
               "WHERE username = '" + username + "' " +
               "AND is_active = TRUE";

         int playerCount = esql.executeQuery(checkPlayer);

         if (playerCount == 0) {
               System.out.println("\nERROR: Player does not exist");
               return;
         }

         System.out.print("\nHow many items would you like to generate? ");
         int count = Integer.parseInt(in.readLine());

         if (count <= 0) {
               System.out.println("\nERROR: Please enter a number greater than 0.");
               return;
         }

         // Generate the requested number of items
         for (int i = 0; i < count; i++) {
               System.out.println("Generating item " + (i + 1) + " of " + count + "...");

               AddRandomItem(esql, username);
         }

      } catch (Exception e) {
         System.err.println("\nERORR: Error generating random items: " + e.getMessage());
      }
   }


   public static void AddRandomItem(EmbeddedSQL esql, String username) {

      try {
         String query =
               "WITH target_player AS ( " +
               "    SELECT player_id, username FROM player " +
               "    WHERE username = '" + username.replace("'", "'") + "' " +
               "    AND is_active = TRUE " +
               "), " +

               // Random equipment set
               "random_set AS ( " +
               "    SELECT set_id, name FROM equipment_set " +
               "    ORDER BY RANDOM() LIMIT 1 " +
               "), " +

               // Random equipment slot
               "random_slot AS ( " +
               "    SELECT slot FROM (VALUES " +
               "        ('Helmet'), ('Chestplate'), " +
               "        ('Leggings'), ('Gloves'), " +
               "        ('Boots'), ('Ring'), " +
               "        ('Bracelet'), ('Tome') " +
               "    ) AS slots(slot) " +
               "    ORDER BY RANDOM() LIMIT 1 " +
               "), " +

               // Generate next instance ID
               "next_instance AS ( " +
               "    SELECT COALESCE(MAX(instance_id), 0) + 1 AS instance_id " +
               "    FROM player_item " +
               "), " +

               // Create item only if player exists
               "new_item AS ( " +
               "    INSERT INTO item (set_id, name, slot, tier) " +
               "    SELECT random_set.set_id, " +
               "           random_set.name || ' ' || random_slot.slot, " +
               "           random_slot.slot, 'Legendary' " +
               "    FROM target_player " +
               "    CROSS JOIN random_set " +
               "    CROSS JOIN random_slot " +
               "    RETURNING item_id " +
               "), " +

               // Assign item to player
               "new_player_item AS ( " +
               "    INSERT INTO player_item (instance_id, player_id, item_id) " +
               "    SELECT next_instance.instance_id, " +
               "           target_player.player_id, " +
               "           new_item.item_id " +
               "    FROM target_player " +
               "    CROSS JOIN new_item " +
               "    CROSS JOIN next_instance " +
               "    RETURNING player_item_id " +
               "), " +

               // Select four random stats
               "random_stats AS ( " +
               "    SELECT chosen.stat_id, chosen.name, " +
               "           ROW_NUMBER() OVER (ORDER BY RANDOM()) AS stat_order " +
               "    FROM ( " +
               "        SELECT stat_id, name FROM stat " +
               "        ORDER BY RANDOM() LIMIT 4 " +
               "    ) AS chosen " +
               "), " +

               // Insert generated stats
               "inserted_stats AS ( " +
               "    INSERT INTO item_stats " +
               "    (player_item_id, stat_id, stat_value, stat_type) " +
               "    SELECT new_player_item.player_item_id, " +
               "           random_stats.stat_id, " +

               "           ROUND((CASE random_stats.name " +
               "               WHEN 'Health' THEN 10 + RANDOM() * 140 " +
               "               WHEN 'Health Regen' THEN RANDOM() * 10 " +
               "               WHEN 'Knockback Resistance' THEN RANDOM() * 10 " +
               "               WHEN 'Cooldown Reduction' THEN RANDOM() * 2 " +
               "               WHEN 'Skill Energy Cost' THEN RANDOM() * 5 " +
               "               WHEN 'Damage to Boss Enemies' THEN RANDOM() * 10 " +
               "               WHEN 'Speed' THEN RANDOM() * 10 " +
               "               WHEN 'Damage' THEN RANDOM() * 10 " +
               "               WHEN 'Healing' THEN RANDOM() * 10 " +
               "               WHEN 'Crit Chance' THEN RANDOM() * 10 " +
               "               WHEN 'Crit Multiplier' THEN RANDOM() * 10 " +
               "               WHEN 'Max Energy' THEN RANDOM() * 10 " +
               "               WHEN 'Energy per Hit' THEN RANDOM() * 5 " +
               "               WHEN 'Thorns' THEN RANDOM() * 10 " +
               "               WHEN 'Attack' THEN RANDOM() * 5 " +
               "           END)::NUMERIC, 3), " +

               "           CASE " +
               "               WHEN random_stats.stat_order = 1 THEN 'Basic' " +
               "               ELSE 'Bonus' " +
               "           END " +

               "    FROM new_player_item " +
               "    CROSS JOIN random_stats " +
               "    RETURNING player_item_id " +
               ") " +

               // Display generated item information
               "SELECT 'Created ' || random_set.name || ' ' || " +
               "random_slot.slot || ' for ' || " +
               "target_player.username AS message " +
               "FROM target_player " +
               "CROSS JOIN random_set " +
               "CROSS JOIN random_slot " +
               "CROSS JOIN ( " +
               "    SELECT COUNT(*) AS stat_count FROM inserted_stats " +
               ") AS stats_done " +
               "WHERE stats_done.stat_count = 4";

         int rowCount = esql.executeMessageQuery(query);

         if (rowCount == 0) {
               System.out.println("\nERROR: Could not generate item. Check player and database data.");
         }

      }
      catch (Exception e) {
         System.err.println(e.getMessage());
      }

   }//end GenerateRandomItem

   public static void RemoveItem(EmbeddedSQL esql) {
      try {
         System.out.print("Enter instance ID of item to remove: ");
         long instanceID = Long.parseLong(in.readLine());

         String query =
               "DELETE FROM player_item " +
               "WHERE instance_id = " + instanceID;

         int rowCount = esql.executeUpdate(query);

         if (rowCount > 0) {
               System.out.println("\nItem successfully removed");
         } else {
               System.out.println("\nNo item found with that instance ID.");
         }

      } catch (Exception e) {
         System.err.println("\nERROR: Error removing item: " + e.getMessage());
      }
   }

   public static void FindHighestItemByStat(EmbeddedSQL esql) {
      try {
         System.out.print("Enter player username: ");
         String username = in.readLine().trim();
         username = username.replace("'", "''");

         // Check username
         String checkUsername =
               "SELECT player_id FROM player " +
               "WHERE username = '" + username + "' " +
               "AND is_active = TRUE";

         if (esql.executeQuery(checkUsername) == 0) {
               System.out.println("\nERROR: Invalid username or player does not exist");
               return;
         }

         System.out.print("Enter item slot (Helmet, Ring, etc.): ");
         String slot = in.readLine().trim();
         slot = slot.replace("'", "''");

         // Check slot
         String checkSlot =
               "SELECT item_id FROM item " +
               "WHERE slot = '" + slot + "' " +
               "LIMIT 1";

         if (esql.executeQuery(checkSlot) == 0) {
               System.out.println("\nERROR: Invalid item slot");
               return;
         }

         System.out.print("Enter stat name (Crit Chance, Damage, etc.): ");
         String stat = in.readLine().trim();
         stat = stat.replace("'", "''");

         // Check stat
         String checkStat =
               "SELECT stat_id FROM stat " +
               "WHERE name = '" + stat + "'";

         if (esql.executeQuery(checkStat) == 0) {
               System.out.println("\nERROR: Invalid stat name");
               return;
         }

         // Find item with highest specified stat
         String query =
               "SELECT p.username, pi.instance_id, " +
               "i.name AS item_name, i.slot, i.tier, " +
               "s.name AS stat_name, ist.stat_value, ist.stat_type " +
               "FROM player p " +
               "JOIN player_item pi ON p.player_id = pi.player_id " +
               "JOIN item i ON pi.item_id = i.item_id " +
               "JOIN item_stats ist ON pi.player_item_id = ist.player_item_id " +
               "JOIN stat s ON ist.stat_id = s.stat_id " +
               "WHERE p.username = '" + username + "' " +
               "AND p.is_active = TRUE " +
               "AND i.slot = '" + slot + "' " +
               "AND s.name = '" + stat + "' " +
               "ORDER BY ist.stat_value DESC " +
               "LIMIT 1";

         int rowCount = esql.executeQuery(query);

         if (rowCount == 0) {
               System.out.println("\nNo matching item found for this player, slot, and stat");
         }

      } catch (Exception e) {
         System.err.println("\nERROR: Error finding highest item: " + e.getMessage());
      }
   }

   public static void DisplayLowestItems(EmbeddedSQL esql) {
      try {
         System.out.print("Enter stat name: ");
         String stat = in.readLine();
         stat = stat.replace("'", "''");

         // Check if stat exists
         String checkStat =
               "SELECT stat_id FROM stat " +
               "WHERE name = '" + stat + "'";

         if (esql.executeQuery(checkStat) == 0) {
               System.out.println("\nERROR: Invalid stat name");
               return;
         }

         // Find the 10 lowest items for that stat
         String query =
               "SELECT p.username, pi.instance_id, " +
               "i.name AS item_name, i.slot, i.tier, " +
               "s.name AS stat_name, ist.stat_value, ist.stat_type " +
               "FROM player p " +
               "JOIN player_item pi ON p.player_id = pi.player_id " +
               "JOIN item i ON pi.item_id = i.item_id " +
               "JOIN item_stats ist ON pi.player_item_id = ist.player_item_id " +
               "JOIN stat s ON ist.stat_id = s.stat_id " +
               "WHERE p.is_active = TRUE " +
               "AND s.name = '" + stat + "' " +
               "ORDER BY ist.stat_value ASC, p.username ASC " +
               "LIMIT 10";

         int rowCount = esql.executeQuery(query);

         if (rowCount == 0) {
               System.out.println("\nNo items found with that stat");
         }

      } catch (Exception e) {
         System.err.println("\nERROR: Error finding lowest items: " + e.getMessage());
      }
   }

   public static void DisplayTopItems(EmbeddedSQL esql) {
      try {
         System.out.print("Enter stat name (Crit Chance, Damage, etc.): ");
         String stat = in.readLine().trim();
         stat = stat.replace("'", "''");

         // Validate stat
         String checkStat =
               "SELECT stat_id FROM stat " +
               "WHERE name = '" + stat + "'";

         if (esql.executeQuery(checkStat) == 0) {
               System.out.println("\nERROR: Invalid stat name");
               return;
         }

         // Find top 10 items across all players and slots
         String query =
               "SELECT p.username, pi.instance_id, " +
               "i.name AS item_name, i.slot, i.tier, " +
               "s.name AS stat_name, ist.stat_value, ist.stat_type " +
               "FROM player p " +
               "JOIN player_item pi ON p.player_id = pi.player_id " +
               "JOIN item i ON pi.item_id = i.item_id " +
               "JOIN item_stats ist ON pi.player_item_id = ist.player_item_id " +
               "JOIN stat s ON ist.stat_id = s.stat_id " +
               "WHERE p.is_active = TRUE " +
               "AND s.name = '" + stat + "' " +
               "ORDER BY ist.stat_value DESC, p.username ASC " +
               "LIMIT 10";

         int rowCount = esql.executeQuery(query);

         if (rowCount == 0) {
               System.out.println("\nNo items found with that stat");
         }

      } catch (Exception e) {
         System.err.println("\nERROR: Error displaying top items: " + e.getMessage());
      }
   }


   public static void FindItemsWithFourStats(EmbeddedSQL esql) {
      try {
         String[] stats = new String[4];

         // Collect four stat names
         for (int i = 0; i < 4; i++) {
               System.out.print("Enter stat " + (i + 1) + ": ");
               stats[i] = in.readLine().trim();
               stats[i] = stats[i].replace("'", "''");

               // Validate stat
               String checkStat =
                  "SELECT stat_id FROM stat " +
                  "WHERE name = '" + stats[i] + "'";

               if (esql.executeQuery(checkStat) == 0) {
                  System.out.println("\nERROR: Invalid stat name: " + stats[i]);
                  return;
               }

               // Prevent duplicate stat inputs
               for (int j = 0; j < i; j++) {
                  if (stats[i].equalsIgnoreCase(stats[j])) {
                     System.out.println("\nERROR: You cannot enter the same stat twice");
                     return;
                  }
               }
         }

         // Find items containing all four specified stats
         String query =
               "SELECT p.username, pi.instance_id, " +
               "i.name AS item_name, i.slot, " +
               "COUNT(DISTINCT s.name) AS matching_stats " +
               "FROM player p " +
               "JOIN player_item pi ON p.player_id = pi.player_id " +
               "JOIN item i ON pi.item_id = i.item_id " +
               "JOIN item_stats ist ON pi.player_item_id = ist.player_item_id " +
               "JOIN stat s ON ist.stat_id = s.stat_id " +
               "WHERE p.is_active = TRUE " +
               "AND s.name IN ('" + stats[0] + "', '" +
                                 stats[1] + "', '" +
                                 stats[2] + "', '" +
                                 stats[3] + "') " +
               "GROUP BY p.username, pi.instance_id, i.name, i.slot " +
               "HAVING COUNT(DISTINCT s.name) = 4 " +
               "ORDER BY p.username, pi.instance_id";

         int rowCount = esql.executeQuery(query);

         if (rowCount == 0) {
               System.out.println("\nNo items found containing all four stats");
         }

      } catch (Exception e) {
         System.err.println("\nERROR: Error finding items with specified stats: " + e.getMessage());
      }
   }

      /*
    * Reads the users choice given from the keyboard
    * @int
    **/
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
