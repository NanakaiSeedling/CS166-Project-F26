# CS166-Project-F26


 Author: [Kayn Thiha](https://github.com/NanakaiSeedling)

## **Project Description**
Database Project for CS166. This is an item and gem database for the game Warlords 2. More information about the project can be found in the report. 

**Languages/tools/technologies used:**
 * Programming Language: Java, SQL
 * Version Control: Git/GitHub
 * Compilation: javac

 ## Installation/Usage
 This application utilizes the CS166 SSH to perform queries and initialize the database table. Ensure you are connected and logged in successfully. 
 1. Clone repository.
 2. Start server using `cs166_db_start`.
 3. Create the database using `createdb -h localhost -p $PGPORT <net_id>_DB_project`.
 4. Initialize the tables using `cs166_psql -p <PORTNUMBER> <net_id>_DB_project < sql/createTable.sql`. Two items and one gem should have already been initiated with the .txt files provided.
 5. Simply run `source compile.sh` to start the program.
 6. Follow any inputs prompted to perform inserts, updates, and removals. The program quits when typing `9` or `99` when the option appears.
 7. Close server using `cs166_db_stop`.
