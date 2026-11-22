package org.incontroll;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.LinkedList;
import java.util.List;

/**
 * This is run during build to create a file with paths to all of the resources for the game
 *   Jar files do not like it when you try to get a list of files in a folder
 *   This seems like the easiest option while maintaining current functionality for development
 * ConfigIterator
 */
public class BuildConfigFileGenerator {
    private static List<String> getFilepathsFromFolder(String folderPath) {
        List<String> filepaths = new LinkedList<>();

        File dir = new File(folderPath);
        for (File f: dir.listFiles()) {
            String path = f.getPath().replace("\\", "/");
            path = path.replace("./src/main/resources", "");
            filepaths.add(path);
        }

        return filepaths;
    }

    public static void main(String[] args) {
        String fPath = "./target/classes/_filelist.txt";

        // https://stackoverflow.com/questions/10840512/transparent-and-os-agnostic-path-handling-in-java
        // just taking this i can't be bothered anymore
        String fSep = System.getProperty("file.separator");
        fPath = fPath.replace("/",fSep).replace("\\",fSep);

        File configListFile = new File(fPath);
        configListFile.getParentFile().mkdirs();
        
        try {
            configListFile.createNewFile();

            try (FileWriter writer = new FileWriter(configListFile)) {
                writer.append("# This is an automatically generated file required for the game to function.\n");

                writer.append("/config/Actions.json\n");

                for (String s : getFilepathsFromFolder("./src/main/resources/config/items")) {
                    writer.append(s + "\n");
                }

                for (String s : getFilepathsFromFolder("./src/main/resources/config/monsters")) {
                    writer.append(s + "\n");
                }

                for (String s : getFilepathsFromFolder("./src/main/resources/config/zoo")) {
                    writer.append(s + "\n");
                }

                for (String s : getFilepathsFromFolder("./src/main/resources/config/rooms")) {
                    writer.append(s + "\n");
                }
            }
        } catch (IOException e) {

        }
    }
}
