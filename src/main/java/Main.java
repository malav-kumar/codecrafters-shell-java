import java.util.Scanner;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;

public class Main {
    public static void main(String[] args) throws Exception {
        Scanner sc = new Scanner(System.in);

        while(true){
            System.out.print("$ ");
            String input = sc.nextLine();

            if(input.equals("exit")){
                return;
            }
            else if(input.startsWith("echo")){
                System.out.println(input.substring(5));
            }
            else if(input.startsWith("type")){
                if(input.substring(5).equals("exit") ||
                   input.substring(5).equals("echo") ||
                   input.substring(5).equals("type")){

                    System.out.println(input.substring(5) + " is a shell builtin");
                }
                else{
                    String pathEnv = System.getenv("PATH");
                    boolean found = false;

                    for(String dir : pathEnv.split(File.pathSeparator)){
                        Path path = Path.of(dir, input.substring(5));

                        if(Files.exists(path) && Files.isExecutable(path)){
                            System.out.println(input.substring(5) + " is " + path);
                            found = true;
                            break;
                        }
                    }

                    if(!found){
                        System.out.println(input.substring(5) + ": not found");
                    }
                }
            }
            else{
                System.out.println(input + ": command not found");
            }
        }
    }
}