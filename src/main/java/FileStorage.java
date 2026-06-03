import java.io.*;

/**
 * Utility class for object serialization
 * and deserialization.
 */
public class FileStorage {

    private FileStorage() {
        throw new AssertionError("Utility class");
    }

    /**
     * Saves an object to a file.
     *
     * @param fileName destination file
     * @param obj object to save
     */
    public static void saveObject(String fileName, Object obj) throws IOException {
        try (FileOutputStream fileOutputStream = new FileOutputStream(fileName)) {
            ObjectOutputStream objectOutput = new ObjectOutputStream(fileOutputStream);
            objectOutput.writeObject(obj);
        }
    }

    /**
     * Loads an object from a file.
     *
     * @param fileName source file
     * @return deserialized object
     */
    public static Object loadObject(String fileName) throws IOException, ClassNotFoundException {
        try (FileInputStream inputStream = new FileInputStream(fileName)) {
            ObjectInputStream objectInput = new ObjectInputStream(inputStream);
            return objectInput.readObject();
        }
    }

    /**
     * Checks a file is exists or not.
     *
     * @param fileName source file
     * @return status boolean
     */
    public static boolean fileExists(String fileName) {
        File file = new File(fileName);
        return file.exists() && !file.isDirectory();
    }
}
