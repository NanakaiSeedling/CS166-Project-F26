#!/bin/bash

# Set PostgreSQL JDBC driver
export CLASSPATH=$PWD/lib/pg73jdbc3.jar

# Create bin directory if it doesn't exist
mkdir -p bin

# Compile Java files
javac -cp "$CLASSPATH" -d bin src/*.java

# Run the program
java -cp "bin:$CLASSPATH" Main $USER"_DB_project" $PGPORT $USER

# Indicate the path of the java compiler to use
#export JAVA_HOME=/usr/csshare/pkgs/jdk1.7.0_17
#export PATH=$JAVA_HOME/bin:$PATH

# Export classpath with the postgressql driver
#export CLASSPATH=$CLASSPATH:$PWD/pg73jdbc3.jar

# compile the java program
#javac EmbeddedSQL.java

#run the java program
#Use your database name, port number and login
#java EmbeddedSQL $USER"_DB" $PGPORT $USER

