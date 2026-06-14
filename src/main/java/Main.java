import java.io.File;
import java.util.Scanner;

public class Main {

    private static String findExecutable(String command) {
        String pathEnv = System.getenv("PATH");

        if (pathEnv == null) {
            return null;
        }

        String[] paths = pathEnv.split(File.pathSeparator);

        for (String dir : paths) {
            File file = new File(dir, command);

            if (file.exists() && file.canExecute()) {
                return file.getAbsolutePath();
            }
        }

        return null;
    }

    public static void main(String[] args) throws Exception {

        Scanner scanner = new Scanner(System.in);

        String currentDirectory =
                new File(System.getProperty("user.dir"))
                        .getCanonicalPath();

        while (true) {

            System.out.print("$ ");

            String input = scanner.nextLine();

            if (input.isEmpty()) {
                continue;
            }

            String[] parts = input.split(" ");
            String command = parts[0];

            // exit
            if (command.equals("exit")) {
                break;
            }

            // echo
            else if (command.equals("echo")) {

                if (input.length() > 5) {
                    System.out.println(input.substring(5));
                } else {
                    System.out.println();
                }
            }

            // pwd
            else if (command.equals("pwd")) {
                System.out.println(currentDirectory);
            }

            // cd
            else if (command.equals("cd")) {

                if (parts.length < 2) {
                    continue;
                }

                String path = parts[1];

                // Handle home directory
                if (path.equals("~")) {
                    path = System.getenv("HOME");
                }

                File dir;

                if (new File(path).isAbsolute()) {
                    dir = new File(path);
                } else {
                    dir = new File(currentDirectory, path);
                }

                try {

                    dir = dir.getCanonicalFile();

                    if (dir.exists() && dir.isDirectory()) {
                        currentDirectory = dir.getAbsolutePath();
                    } else {
                        System.out.println(
                                "cd: " + parts[1] + ": No such file or directory"
                        );
                    }

                } catch (Exception e) {
                    System.out.println(
                            "cd: " + parts[1] + ": No such file or directory"
                    );
                }
            }

            // type
            else if (command.equals("type")) {

                if (parts.length < 2) {
                    continue;
                }

                String target = parts[1];

                if (target.equals("echo")
                        || target.equals("exit")
                        || target.equals("type")
                        || target.equals("pwd")
                        || target.equals("cd")) {

                    System.out.println(target + " is a shell builtin");
                } else {

                    String executable = findExecutable(target);

                    if (executable != null) {
                        System.out.println(target + " is " + executable);
                    } else {
                        System.out.println(target + ": not found");
                    }
                }
            }

            // external program
            else {

                String executable = findExecutable(command);

                if (executable != null) {

                    ProcessBuilder pb =
                            new ProcessBuilder(parts);

                    pb.directory(new File(currentDirectory));

                    Process process = pb.start();

                    process.getInputStream()
                            .transferTo(System.out);

                    process.getErrorStream()
                            .transferTo(System.err);

                    process.waitFor();

                } else {
                    System.out.println(command + ": command not found");
                }
            }
        }

        scanner.close();
    }
}