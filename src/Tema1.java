import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.*;

public class Tema1 {
    public static void main(String[] args) {
        Config config = new Config(args[0], args[1], args[2]);
        SharedData sharedData = new SharedData(config);

        MyThread[] thread = new MyThread[config.P];

        for (int i = 0; i < config.P; i++) {
            thread[i] = new MyThread(i, config, sharedData);
            thread[i].start();
        }
        for (int i = 0; i < config.P; i++) {
            try {
                thread[i].join();
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }
    }

    public static void printLog(String message) {
//        try {
//            FileWriter fileWriter = new FileWriter(new File("log.txt"));
//            fileWriter.write(message + "\n");
//            fileWriter.close();
//        } catch (IOException ex) {
//            ex.printStackTrace();
//        }
    }
}