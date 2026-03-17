import java.io.File;
import java.io.*;
import java.util.Scanner;

public class Config {
    public int P;

    public String output_dir = "outFiles";

    public String fisier_articole;
    public String fisier_suplimentar;

    public int N_FILES;

    public String languages_file;
    public String categories_file;
    public String english_linking_words_file;

    public File base;


    public Config(String arg1, String arg2, String arg3) {
        P = Integer.parseInt(arg1);
        fisier_articole = arg2;
        fisier_suplimentar = arg3;

        try {
            File article_file = new File(fisier_articole);
            base = article_file.getAbsoluteFile().getParentFile();
            Scanner myReader1 = new Scanner(article_file);
            N_FILES = Integer.parseInt(myReader1.nextLine());
        } catch (FileNotFoundException e) {
            Tema1.printLog("cant open arg[1] file");
            e.printStackTrace();
        }

        try (Scanner myReader2 = new Scanner(new File(fisier_suplimentar))) {
            myReader2.nextLine();
            languages_file = myReader2.nextLine();
            categories_file = myReader2.nextLine();
            english_linking_words_file = myReader2.nextLine();
        } catch (FileNotFoundException e) {
            Tema1.printLog("cant open arg[2] file");
            e.printStackTrace();
        }
    }

    @Override
    public String toString() {
        String ret = "N_FILES: " + N_FILES + " languages_file: " + languages_file + " categories_file: " + categories_file
        + " english_linking_words_file: " + english_linking_words_file;

        return ret;
    }
}
