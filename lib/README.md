# lib/

The project needs `objectdb.jar` here, and it is **not committed** to git because it is a
third-party binary.

## Get it

Pick one:

1. **Direct download** (what this project was built and tested against):

   ```
   curl -L -o lib/objectdb.jar https://m2.objectdb.com/com/objectdb/objectdb/2.9.6/objectdb-2.9.6.jar
   ```

2. **Official SDK zip**: download from <https://www.objectdb.com/download>, unzip it, and copy
   the `objectdb.jar` from the `bin` folder into this folder.

After that the file must be `lib/objectdb.jar` and `./build.sh` will find it.

## Eclipse

Right-click the project -> Build Path -> Configure Build Path -> Libraries -> Classpath ->
Add External JARs -> pick `lib/objectdb.jar`.
