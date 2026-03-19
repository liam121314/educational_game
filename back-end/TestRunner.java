import java.io.*;
import java.lang.reflect.*;

public class TestRunner {
    public static void main(String[] args) {
        if (args.length < 1) {
            System.err.println("Usage: java TestRunner <ClassName>");
            System.exit(1);
        }
        
        String className = args[0];
        
        try {
            // Redirect System.out to capture output
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            PrintStream originalOut = System.out;
            PrintStream ps = new PrintStream(baos);
            System.setOut(ps);
            
            // Load the class using reflection
            Class<?> userClass = Class.forName(className);
            
            // Find the run() method
            Method runMethod = userClass.getDeclaredMethod("run");
            runMethod.setAccessible(true);
            
            // Invoke the run() method
            runMethod.invoke(null); // null because it's static
            
            // Restore System.out
            System.setOut(originalOut);
            
            // Get the captured output
            String output = baos.toString();
            
            // Print the captured output (this goes back to Node.js)
            System.out.println(output);
            
        } catch (ClassNotFoundException e) {
            System.err.println("ERROR: Class not found: " + className);
            System.exit(1);
        } catch (NoSuchMethodException e) {
            System.err.println("ERROR: run() method not found in class");
            System.exit(1);
        } catch (Exception e) {
            System.err.println("ERROR: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }
}