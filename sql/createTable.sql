DROP TABLE IF EXISTS player CASCADE;
DROP TABLE IF EXISTS equipment_set CASCADE;
DROP TABLE IF EXISTS item CASCADE;
DROP TABLE IF EXISTS player_item CASCADE;
DROP TABLE IF EXISTS player_item_import CASCADE;
DROP TABLE IF EXISTS stat CASCADE;
DROP TABLE IF EXISTS item_stats CASCADE;
DROP TABLE IF EXISTS gem CASCADE;
DROP TABLE IF EXISTS gem_stats CASCADE;
DROP TABLE IF EXISTS gem_import CASCADE;


CREATE TABLE player (
    player_id BIGINT GENERATED ALWAYS AS IDENTITY, -- automatically generates IDs 
    username VARCHAR(16) NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE, 

    CONSTRAINT pk_player PRIMARY KEY (player_id),
    CONSTRAINT uq_player_username UNIQUE (username),
    CONSTRAINT chk_username_length CHECK (LENGTH(username) >= 3)
);

\copy player(username) FROM 'sql/player.txt'; 

CREATE TABLE equipment_set (
    set_id BIGINT GENERATED ALWAYS AS IDENTITY,
    name VARCHAR(100) NOT NULL,
    description TEXT,

    CONSTRAINT pk_equipment_set PRIMARY KEY (set_id),
    CONSTRAINT uq_equipment_set_name UNIQUE (name)
);

\copy equipment_set(name, description) FROM 'sql/set.txt' WITH DELIMITER ';'; 

CREATE TABLE item (
    item_id BIGINT GENERATED ALWAYS AS IDENTITY,
    set_id BIGINT NOT NULL,
    name VARCHAR(100) NOT NULL,
    slot VARCHAR(20) NOT NULL,
    tier VARCHAR(20) NOT NULL,

    CONSTRAINT pk_item PRIMARY KEY (item_id),

    CONSTRAINT fk_item_set
        FOREIGN KEY (set_id)
        REFERENCES equipment_set(set_id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_item_slot
        CHECK (slot IN (
            'Helmet',
            'Chestplate',
            'Leggings',
            'Gloves',
            'Boots',
            'Ring',
            'Bracelet',
            'Tome'
        )),

    CONSTRAINT chk_item_tier
        CHECK (tier IN ('Sovereign', 'Legendary'))
);

\copy item(set_id, name, slot, tier) FROM 'sql/item.txt' WITH DELIMITER ';'; 

CREATE TABLE player_item (
    player_item_id BIGINT GENERATED ALWAYS AS IDENTITY,
    instance_id BIGINT NOT NULL,
    player_id BIGINT NOT NULL,
    item_id BIGINT NOT NULL,

    CONSTRAINT pk_player_item PRIMARY KEY (player_item_id),

    CONSTRAINT fk_player_item_player
        FOREIGN KEY (player_id)
        REFERENCES player(player_id)
        ON DELETE RESTRICT, -- prevents deletion of a player who still owns items 

    CONSTRAINT fk_player_item_item
        FOREIGN KEY (item_id)
        REFERENCES item(item_id)
        ON DELETE RESTRICT

    -- CONSTRAINT uq_player_item_instance UNIQUE (player_id, instance_id)
);

CREATE TABLE stat (
    stat_id BIGINT GENERATED ALWAYS AS IDENTITY,
    name VARCHAR(60) NOT NULL,

    CONSTRAINT pk_stat PRIMARY KEY (stat_id),
    CONSTRAINT uq_stat_name UNIQUE (name)
);

\copy stat(name) FROM 'sql/statpool.txt'; 

CREATE TABLE item_stats (
    player_item_id BIGINT NOT NULL,
    stat_id BIGINT NOT NULL,
    stat_value NUMERIC(10,3) NOT NULL,
    stat_type VARCHAR(10) NOT NULL,

    PRIMARY KEY (player_item_id, stat_id, stat_type),

    FOREIGN KEY (player_item_id)
        REFERENCES player_item(player_item_id)
        ON DELETE CASCADE,

    FOREIGN KEY (stat_id)
        REFERENCES stat(stat_id)
        ON DELETE RESTRICT,

    CHECK (stat_type IN ('Basic', 'Bonus'))
);

CREATE TABLE player_item_import (
    username VARCHAR(50),
    instance_id INTEGER,
    set_name VARCHAR(100),
    slot VARCHAR(20),
    tier VARCHAR(20),
    stat_name VARCHAR(60),
    stat_value NUMERIC(10,3),
    stat_type VARCHAR(10)
);

\copy player_item_import FROM 'sql/player_item_stats.txt' WITH (FORMAT csv, DELIMITER ';', HEADER true); 
--added a header to the .txt because so much stuff was on there i kinda forgot what lines were what

INSERT INTO player_item (player_id, item_id, instance_id)
SELECT DISTINCT
    p.player_id,
    i.item_id,
    imp.instance_id
FROM player_item_import imp
JOIN player p
    ON TRIM(p.username) = TRIM(imp.username)
JOIN item i
    ON i.name = imp.set_name
    AND i.slot = imp.slot
    AND i.tier = imp.tier;

INSERT INTO item_stats (
    player_item_id,
    stat_id,
    stat_value,
    stat_type
)
SELECT
    pi.player_item_id,
    s.stat_id,
    imp.stat_value,
    imp.stat_type
FROM player_item_import imp
JOIN player p
    ON TRIM(p.username) = TRIM(imp.username)
JOIN item i
    ON i.name = imp.set_name
   AND i.slot = imp.slot
   AND i.tier = imp.tier
JOIN player_item pi
    ON pi.player_id = p.player_id
   AND pi.item_id = i.item_id
   AND pi.instance_id = imp.instance_id
JOIN stat s
    ON s.name = imp.stat_name;

CREATE TABLE gem (
    gem_id BIGINT GENERATED ALWAYS AS IDENTITY,
    player_id BIGINT NOT NULL,
    player_item_id BIGINT,
    name VARCHAR(100) NOT NULL,

    CONSTRAINT pk_gem PRIMARY KEY (gem_id),

    CONSTRAINT fk_gem_player
        FOREIGN KEY (player_id)
        REFERENCES player(player_id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_gem_player_item
        FOREIGN KEY (player_item_id)
        REFERENCES player_item(player_item_id)
        ON DELETE SET NULL
);

CREATE TABLE gem_stats (
    gem_stat_id BIGINT GENERATED ALWAYS AS IDENTITY,
    gem_id BIGINT NOT NULL,
    stat_id BIGINT NOT NULL,
    stat_value NUMERIC(10,3) NOT NULL,
    stat_type VARCHAR(10) NOT NULL,

    CONSTRAINT pk_gem_stats PRIMARY KEY (gem_stat_id),

    CONSTRAINT fk_gem_stats_gem
        FOREIGN KEY (gem_id)
        REFERENCES gem(gem_id)
        ON DELETE CASCADE,

    CONSTRAINT fk_gem_stats_stat
        FOREIGN KEY (stat_id)
        REFERENCES stat(stat_id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_gem_stats_type
        CHECK (stat_type IN ('Basic', 'Bonus')),

    CONSTRAINT uq_gem_stat_type
        UNIQUE (gem_id, stat_id, stat_type)
);

CREATE TABLE gem_import (
    username VARCHAR(100),
    gem_name VARCHAR(100),
    stat_name VARCHAR(100),
    stat_value INTEGER,
    stat_type VARCHAR(50)
);

\copy gem_import FROM 'sql/gem_item_stats.txt' WITH (FORMAT csv, DELIMITER ';', HEADER true); 

WITH imported_gems AS (
    SELECT DISTINCT
        p.player_id,
        imp.gem_name
    FROM gem_import imp
    JOIN player p
        ON TRIM(p.username) = TRIM(imp.username)
    WHERE p.is_active = TRUE
),

inserted_gems AS (
    INSERT INTO gem (player_id, player_item_id, name)
    SELECT
        player_id,
        NULL,
        gem_name
    FROM imported_gems
    RETURNING gem_id, player_id, name
)

INSERT INTO gem_stats (
    gem_id,
    stat_id,
    stat_value,
    stat_type
)
SELECT
    g.gem_id,
    s.stat_id,
    imp.stat_value,
    imp.stat_type
FROM gem_import imp
JOIN player p
    ON TRIM(p.username) = TRIM(imp.username)
JOIN inserted_gems g
    ON g.player_id = p.player_id
   AND g.name = imp.gem_name
JOIN stat s
    ON s.name = imp.stat_name;

CREATE INDEX idx_item_set
    ON item(set_id);

CREATE INDEX idx_player_item_player
    ON player_item(player_id);

CREATE INDEX idx_player_item_item
    ON player_item(item_id);

CREATE INDEX idx_item_stats_stat
    ON item_stats(stat_id);

CREATE INDEX idx_gem_player_item
    ON gem(player_item_id);

CREATE INDEX idx_gem_stats_gem
    ON gem_stats(gem_id);

CREATE INDEX idx_gem_stats_stat
    ON gem_stats(stat_id);


-- check if bonus stats are exactly 3
CREATE OR REPLACE FUNCTION check_item_bonus_stats()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    checked_item_id BIGINT;
    bonus_count INTEGER;
BEGIN
    IF TG_TABLE_NAME = 'player_item' THEN
        IF TG_OP = 'DELETE' THEN
            RETURN OLD;
        END IF;

        checked_item_id := NEW.player_item_id;
    ELSE
        IF TG_OP = 'DELETE' THEN
            checked_item_id := OLD.player_item_id;
        ELSE
            checked_item_id := NEW.player_item_id;
        END IF;
    END IF;

    -- The owned item may have been deleted.
    IF NOT EXISTS (
        SELECT 1
        FROM player_item
        WHERE player_item_id = checked_item_id
    ) THEN
        RETURN NULL;
    END IF;

    SELECT COUNT(*)
    INTO bonus_count
    FROM item_stats
    WHERE player_item_id = checked_item_id
      AND stat_type = 'Bonus';

    IF bonus_count <> 3 THEN
        RAISE EXCEPTION
            'Owned item % must have exactly 3 bonus stats; found %.',
            checked_item_id,
            bonus_count;
    END IF;

    RETURN NULL;
END;
$$;

CREATE OR REPLACE FUNCTION check_gem_limit()
RETURNS TRIGGER AS $$
BEGIN
    IF NEW.player_item_id IS NOT NULL THEN
        IF (
            SELECT COUNT(*)
            FROM gem
            WHERE player_item_id = NEW.player_item_id
              AND gem_id <> COALESCE(NEW.gem_id, -1)
        ) >= 2 THEN
            RAISE EXCEPTION 'An item can only have 2 equipped gems!';
        END IF;
    END IF;

    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_check_gem_limit
BEFORE INSERT OR UPDATE OF player_item_id
ON gem
FOR EACH ROW
EXECUTE PROCEDURE check_gem_limit();


CREATE CONSTRAINT TRIGGER trg_check_item_bonus_stats
AFTER INSERT OR UPDATE
ON player_item
DEFERRABLE INITIALLY DEFERRED
FOR EACH ROW
EXECUTE PROCEDURE check_item_bonus_stats();


CREATE CONSTRAINT TRIGGER trg_check_item_stats_bonus
AFTER INSERT OR UPDATE OR DELETE
ON item_stats
DEFERRABLE INITIALLY DEFERRED
FOR EACH ROW
EXECUTE PROCEDURE check_item_bonus_stats();

--creates view to see if a player has completed an item set or not 
CREATE VIEW player_set_completion AS
SELECT
    p.player_id,
    p.username,
    s.set_id,
    s.name AS set_name
FROM player p
CROSS JOIN equipment_set s
WHERE
    EXISTS (
        SELECT 1
        FROM item i
        WHERE i.set_id = s.set_id
    )
    AND NOT EXISTS (
        SELECT 1
        FROM item i
        WHERE i.set_id = s.set_id
          AND NOT EXISTS (
              SELECT 1
              FROM player_item pi
              WHERE pi.player_id = p.player_id
                AND pi.item_id = i.item_id
          )
    );