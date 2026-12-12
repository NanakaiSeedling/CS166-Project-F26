import java.io.*;

public class PlayerInventoryQuery {

    public static void DisplayInventory(EmbeddedSQL esql) {
        try {
            String query =
                "SELECT p.player_id, p.username, " +
                "(SELECT COUNT(*) FROM player_item pi " +
                " WHERE pi.player_id = p.player_id) AS total_items, " +

                "(SELECT COUNT(DISTINCT pi.player_item_id) " +
                " FROM player_item pi " +
                " JOIN gem g ON pi.player_item_id = g.player_item_id " +
                " WHERE pi.player_id = p.player_id) AS items_with_gems, " +

                "(SELECT COUNT(*) FROM gem g " +
                " WHERE g.player_id = p.player_id) AS total_gems, " +

                "(SELECT COUNT(*) FROM gem g " +
                " WHERE g.player_id = p.player_id " +
                " AND g.player_item_id IS NOT NULL) AS equipped_gems, " +

                "(SELECT COUNT(*) FROM gem g " +
                " WHERE g.player_id = p.player_id " +
                " AND g.player_item_id IS NULL) AS unequipped_gems " +

                "FROM player p " +
                "WHERE p.is_active = TRUE " +
                "ORDER BY p.player_id";

            esql.executeQuery(query);

        } catch (Exception e) {
            System.err.println("\nERROR: Error displaying players: " + e.getMessage());
        }
    }

}
