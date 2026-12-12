import java.io.*;

public class GemQuery {

    static BufferedReader in = new BufferedReader(new InputStreamReader(System.in));

    public static void GemQuery(EmbeddedSQL esql) {
        boolean keepon = true;

        while (keepon) {
            PlayerInventoryQuery.DisplayInventory(esql);
            System.out.println("\nGEM MENU");
            System.out.println("--------");
            System.out.println("1. Display Player Gems");
            System.out.println("2. Display Gem Stats");
            System.out.println("3. Generate Random Gem(s) to Player");
            System.out.println("4. Equip Gem");
            System.out.println("5. Unequip Gem");
            System.out.println("6. Remove Gem");
            System.out.println("7. Find Highest Gem by Stat");
            System.out.println("8. Display Top 5 Gems");
            System.out.println("9. Display Lowest 5 Gems");
            System.out.println("10. Find Gems with Four Stats");
            System.out.println("99. < EXIT");

            switch (readChoice()) {
                case 1: DisplayPlayerGems(esql); break;
                case 2: DisplayGemStats(esql); break;
                case 3: GenerateRandomGems(esql); break;
                case 4: EquipGem(esql); break;
                case 5: UnequipGem(esql); break;
                case 6: RemoveGem(esql); break;
                case 7: FindHighestGemByStat(esql); break;
                case 8: DisplayTopGems(esql); break;
                case 9: DisplayLowestGems(esql); break;
                case 10: FindGemsWithFourStats(esql); break;
                case 99: keepon = false; break;
                default: System.out.println("Unrecognized choice!"); break;
            }
        }
    }

    public static void DisplayPlayerGems(EmbeddedSQL esql) {
        try {
            System.out.print("\tEnter player username: ");
            String username = in.readLine().replace("'", "''");

            String query =
                "SELECT g.gem_id, g.name AS gem_name, " +
                "CASE WHEN g.player_item_id IS NULL THEN 'Unequipped' " +
                "ELSE 'Equipped' END AS equipped_status, " +
                "pi.instance_id, i.name AS equipped_item " +
                "FROM player p " +
                "JOIN gem g ON p.player_id = g.player_id " +
                "LEFT JOIN player_item pi ON g.player_item_id = pi.player_item_id " +
                "LEFT JOIN item i ON pi.item_id = i.item_id " +
                "WHERE p.username = '" + username + "' " +
                "AND p.is_active = TRUE " +
                "ORDER BY g.gem_id";

            int rowCount = esql.executeQuery(query);

            if (rowCount == 0) {
                System.out.println("\nNo gems found for this player");
            }

        } catch (Exception e) {
            System.err.println("\nERROR: Error displaying gems: " + e.getMessage());
        }
    }

    public static void DisplayGemStats(EmbeddedSQL esql) {
        try {
            System.out.print("\tEnter gem ID: ");
            long gemID = Long.parseLong(in.readLine());

            String query =
                "SELECT g.gem_id, g.name AS gem_name, " +
                "s.name AS stat_name, gs.stat_value, gs.stat_type " +
                "FROM gem g " +
                "JOIN gem_stats gs ON g.gem_id = gs.gem_id " +
                "JOIN stat s ON gs.stat_id = s.stat_id " +
                "WHERE g.gem_id = " + gemID + " " +
                "ORDER BY s.name";

            int rowCount = esql.executeQuery(query);

            if (rowCount == 0) {
                System.out.println("\nNo gem found with that ID");
            }

        } catch (Exception e) {
            System.err.println("\nERROR: Error displaying gem stats: " + e.getMessage());
        }
    }

    public static void GenerateRandomGems(EmbeddedSQL esql) {
        try {
            System.out.print("\tEnter player username: ");
            String username = in.readLine();

            String escapedUsername = username.replace("'", "''");

            String checkPlayer =
                "SELECT player_id FROM player " +
                "WHERE username = '" + escapedUsername + "' " +
                "AND is_active = TRUE";

            if (esql.executeQuery(checkPlayer) == 0) {
                System.out.println("\nERROR: Player does not exist");
                return;
            }

            System.out.print("\nHow many gems would you like to generate? ");
            int count = Integer.parseInt(in.readLine());

            if (count <= 0) {
                System.out.println("\nERROR: Please enter a number greater than 0.");
                return;
            }

            for (int i = 0; i < count; i++) {
                System.out.println("\nGenerating gem " + (i + 1) + " of " + count + "...");
                GenerateRandomGem(esql, username);
            }

        } catch (Exception e) {
            System.err.println("Error generating gems: " + e.getMessage());
        }
    }

    // Generate one random gem

   public static void GenerateRandomGem(EmbeddedSQL esql, String username) {
      try {
         String query =
               "WITH target_player AS ( " +
               "    SELECT player_id, username FROM player " +
               "    WHERE username = '" + username.replace("''", "'") + "' " +
               "    AND is_active = TRUE " +
               "), " +

               // Random gem name
               "random_gem_name AS ( " +
               "    SELECT gem_name FROM (VALUES " +
               "        ('Ruby Gem'), " +
               "        ('Sapphire Gem'), " +
               "        ('Emerald Gem'), " +
               "        ('Amethyst Gem'), " +
               "        ('Topaz Gem'), " +
               "        ('Diamond Gem'), " +
               "        ('Obsidian Gem'), " +
               "        ('Garnet Gem') " +
               "    ) AS gem_names(gem_name) " +
               "    ORDER BY RANDOM() LIMIT 1 " +
               "), " +

               // Select four random stats
               "random_stats AS ( " +
               "    SELECT stat_id, name, " +
               "    ROW_NUMBER() OVER (ORDER BY RANDOM()) AS rn " +
               "    FROM ( " +
               "        SELECT stat_id, name FROM stat " +
               "        ORDER BY RANDOM() LIMIT 4 " +
               "    ) AS chosen " +
               "), " +

               // Create gem and assign it to player
               "new_gem AS ( " +
               "    INSERT INTO gem (player_id, player_item_id, name) " +
               "    SELECT tp.player_id, NULL, rgn.gem_name " +
               "    FROM target_player tp " +
               "    CROSS JOIN random_gem_name rgn " +
               "    RETURNING gem_id, player_id " +
               "), " +

               "inserted_stats AS ( " +
               "    INSERT INTO gem_stats " +
               "    (gem_id, stat_id, stat_value, stat_type) " +
               "    SELECT new_gem.gem_id, " +
               "           random_stats.stat_id, " +
               "           ROUND((CASE random_stats.name " +
               "               WHEN 'Health' THEN 10 + RANDOM() * 70 " +
               "               WHEN 'Health Regen' THEN RANDOM() * 5 " +
               "               WHEN 'Knockback Resistance' THEN RANDOM() * 5 " +
               "               WHEN 'Cooldown Reduction' THEN RANDOM() * 1 " +
               "               WHEN 'Skill Energy Cost' THEN RANDOM() * 2 " +
               "               WHEN 'Damage to Boss Enemies' THEN RANDOM() * 5 " +
               "               WHEN 'Speed' THEN RANDOM() * 5 " +
               "               WHEN 'Damage' THEN RANDOM() * 5 " +
               "               WHEN 'Healing' THEN RANDOM() * 5 " +
               "               WHEN 'Crit Chance' THEN RANDOM() * 5 " +
               "               WHEN 'Crit Multiplier' THEN RANDOM() * 5 " +
               "               WHEN 'Max Energy' THEN RANDOM() * 5 " +
               "               WHEN 'Energy per Hit' THEN RANDOM() * 2 " +
               "               WHEN 'Thorns' THEN RANDOM() * 5 " +
               "               WHEN 'Attack' THEN RANDOM() * 2 " +
               "           END)::NUMERIC, 3), " +
               "           CASE " +
               "               WHEN random_stats.stat_order = 1 THEN 'Basic' " +
               "               ELSE 'Bonus' " +
               "           END " +
               "    FROM new_gem " +
               "    CROSS JOIN random_stats " +
               "    RETURNING gem_id " +
               ") " + 

               // Display generated gem information
               "SELECT 'Created ' || rgn.gem_name || " +
               "' for ' || tp.username AS message " +
               "FROM target_player tp " +
               "CROSS JOIN random_gem_name rgn " +
               "CROSS JOIN ( " +
               "    SELECT COUNT(*) AS stat_count FROM inserted_stats " +
               ") x " +
               "WHERE x.stat_count = 4";

         esql.executeMessageQuery(query);

      } catch (Exception e) {
         System.err.println("\nERROR: Error generating gem: " + e.getMessage());
      }
   }


    public static void EquipGem(EmbeddedSQL esql) {
        try {
            System.out.print("\tEnter player username: ");
            String username = in.readLine().replace("'", "''");

            System.out.print("\tEnter gem ID: ");
            long gemID = Long.parseLong(in.readLine());

            System.out.print("\tEnter item instance ID: ");
            long instanceID = Long.parseLong(in.readLine());

            String query =
                "UPDATE gem g " +
                "SET player_item_id = pi.player_item_id " +
                "FROM player_item pi, player p " +
                "WHERE g.gem_id = " + gemID + " " +
                "AND pi.instance_id = " + instanceID + " " +
                "AND g.player_id = p.player_id " +
                "AND pi.player_id = p.player_id " +
                "AND p.username = '" + username + "' " +
                "AND p.is_active = TRUE " +
                "AND g.player_item_id IS NULL " +
                "AND (SELECT COUNT(*) FROM gem existing " +
                "     WHERE existing.player_item_id = pi.player_item_id) < 2";

            int rowCount = esql.executeUpdate(query);

            if (rowCount > 0) {
                System.out.println("\nGem equipped successfully");
            } else {
                System.out.println("\nGem could not be equipped. Check the gem, item, ownership, and equipment limit.");
            }

        } catch (Exception e) {
            System.err.println("\nERROR: Error equipping gem: " + e.getMessage());
        }
    }

    public static void UnequipGem(EmbeddedSQL esql) {
        try {
            System.out.print("\tEnter gem ID to unequip: ");
            long gemID = Long.parseLong(in.readLine());

            String query =
                "UPDATE gem SET player_item_id = NULL " +
                "WHERE gem_id = " + gemID + " " +
                "AND player_item_id IS NOT NULL";

            int rowCount = esql.executeUpdate(query);

            if (rowCount > 0) {
                System.out.println("\nGem unequipped successfully");
            } else {
                System.out.println("\nGem does not exist or is already unequipped");
            }

        } catch (Exception e) {
            System.err.println("\nERROR: Error unequipping gem: " + e.getMessage());
        }
    }

    public static void RemoveGem(EmbeddedSQL esql) {
        try {
            System.out.print("\tEnter gem ID to remove: ");
            long gemID = Long.parseLong(in.readLine());

            String query =
                "DELETE FROM gem WHERE gem_id = " + gemID;

            int rowCount = esql.executeUpdate(query);

            if (rowCount > 0) {
                System.out.println("\nGem removed successfully");
            } else {
                System.out.println("\nGem does not exist");
            }

        } catch (Exception e) {
            System.err.println("\nERROR: Error removing gem: " + e.getMessage());
        }
    }

    public static void FindHighestGemByStat(EmbeddedSQL esql) {
        try {
            System.out.print("\tEnter player username: ");
            String username = in.readLine().replace("'", "''");

            System.out.print("\tEnter stat name: ");
            String stat = in.readLine().replace("'", "''");

            String query =
                "SELECT p.username, g.gem_id, g.name AS gem_name, " +
                "s.name AS stat_name, gs.stat_value, gs.stat_type " +
                "FROM player p " +
                "JOIN gem g ON p.player_id = g.player_id " +
                "JOIN gem_stats gs ON g.gem_id = gs.gem_id " +
                "JOIN stat s ON gs.stat_id = s.stat_id " +
                "WHERE p.username = '" + username + "' " +
                "AND p.is_active = TRUE " +
                "AND s.name = '" + stat + "' " +
                "ORDER BY gs.stat_value DESC " +
                "LIMIT 1";

            int rowCount = esql.executeQuery(query);

            if (rowCount == 0) {
                System.out.println("\nNo gems found with that stat for this player");
            }

        } catch (Exception e) {
            System.err.println("\nERROR: Error finding highest gem: " + e.getMessage());
        }
    }

    public static void DisplayTopGems(EmbeddedSQL esql) {
        DisplayRankedGems(esql, true);
    }

    public static void DisplayLowestGems(EmbeddedSQL esql) {
        DisplayRankedGems(esql, false);
    }

    public static void DisplayRankedGems(EmbeddedSQL esql, boolean highest) {
        try {
            System.out.print("\tEnter stat name: ");
            String stat = in.readLine().replace("'", "''");

            String order = highest ? "DESC" : "ASC";

            String query =
                "SELECT p.username, g.gem_id, g.name AS gem_name, " +
                "s.name AS stat_name, gs.stat_value, gs.stat_type " +
                "FROM player p " +
                "JOIN gem g ON p.player_id = g.player_id " +
                "JOIN gem_stats gs ON g.gem_id = gs.gem_id " +
                "JOIN stat s ON gs.stat_id = s.stat_id " +
                "WHERE p.is_active = TRUE " +
                "AND s.name = '" + stat + "' " +
                "ORDER BY gs.stat_value " + order + ", p.username ASC " +
                "LIMIT 5";

            int rowCount = esql.executeQuery(query);

            if (rowCount == 0) {
                System.out.println("No gems found with that stat");
            }

        } catch (Exception e) {
            System.err.println("\nERROR: Error ranking gems: " + e.getMessage());
        }
    }

    public static void FindGemsWithFourStats(EmbeddedSQL esql) {
        try {
            String[] stats = new String[4];

            for (int i = 0; i < 4; i++) {
                System.out.print("\tEnter stat " + (i + 1) + ": ");
                stats[i] = in.readLine().replace("'", "''");

                for (int j = 0; j < i; j++) {
                    if (stats[i].equalsIgnoreCase(stats[j])) {
                        System.out.println("You cannot enter the same stat twice");
                        return;
                    }
                }

                String checkStat =
                    "SELECT stat_id FROM stat WHERE name = '" + stats[i] + "'";

                if (esql.executeQuery(checkStat) == 0) {
                    System.out.println("Invalid stat name!");
                    return;
                }
            }

            String query =
                "SELECT p.username, g.gem_id, g.name AS gem_name, " +
                "COUNT(DISTINCT s.name) AS matching_stats " +
                "FROM player p " +
                "JOIN gem g ON p.player_id = g.player_id " +
                "JOIN gem_stats gs ON g.gem_id = gs.gem_id " +
                "JOIN stat s ON gs.stat_id = s.stat_id " +
                "WHERE p.is_active = TRUE " +
                "AND s.name IN ('" + stats[0] + "', '" +
                    stats[1] + "', '" + stats[2] + "', '" + stats[3] + "') " +
                "GROUP BY p.username, g.gem_id, g.name " +
                "HAVING COUNT(DISTINCT s.name) = 4 " +
                "ORDER BY p.username, g.gem_id";

            int rowCount = esql.executeQuery(query);

            if (rowCount == 0) {
                System.out.println("\nNo gems found containing all four stats");
            }

        } catch (Exception e) {
            System.err.println("\nERROR: Error finding gems with four stats: " + e.getMessage());
        }
    }

    public static int readChoice() {
        int input;

        do {
            System.out.print("Please make your choice: ");
            try {
                input = Integer.parseInt(in.readLine());
                break;
            } catch (Exception e) {
                System.out.println("Your input is invalid!");
            }
        } while (true);

        return input;
    }
}

