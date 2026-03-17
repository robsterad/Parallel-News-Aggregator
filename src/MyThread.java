import com.fasterxml.jackson.core.exc.StreamReadException;
import com.fasterxml.jackson.databind.DatabindException;

import java.io.FileWriter;
import java.util.*;
import java.util.concurrent.BrokenBarrierException;
import java.util.concurrent.ConcurrentSkipListSet;
import java.util.concurrent.atomic.AtomicInteger;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;

public class MyThread extends Thread{
    private int id;
    Config config;
    SharedData sharedData;

    private int start, end;
    Map<String, Integer> localWordCount = new HashMap<>();

    public MyThread(int id, Config config, SharedData sharedData) {
        this.id = id;
        this.config = config;
        this.sharedData = sharedData;

        start = (int)(id * (double) config.N_FILES / config.P);
        end = (int)((id + 1) * (double) config.N_FILES / config.P);
        if (end > config.N_FILES) {
            end = config.N_FILES;
        }
    }

    @Override
    public void run() {
        try (Scanner myReader1 = new Scanner(new File(config.fisier_articole))) {
            myReader1.nextLine(); // go over N_FILES
            for (int j = 0; j < start; j++) {
                myReader1.nextLine();
            }
            for (int j = start; j < end; j++) {
                String fileName = myReader1.nextLine();
                File f = new File(config.base, fileName);

                Article[] articles = sharedData.mapper.readValue(f, Article[].class);
                for (Article a : articles) {
                    sharedData.uuidCounter.merge(a.uuid, 1, Integer::sum);
                    sharedData.titleCounter.merge(a.title, 1, Integer::sum);
                    sharedData.totalArticles.incrementAndGet();
                }
            }
        } catch (FileNotFoundException e) {
            Tema1.printLog(e.toString());
        } catch (StreamReadException e) {
            throw new RuntimeException(e);
        } catch (DatabindException e) {
            throw new RuntimeException(e);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        // wait for all threads to finish making the blacklist
        try {
            sharedData.firstIteration.await();
        } catch (BrokenBarrierException | InterruptedException e){
            e.printStackTrace();
        }

//        if (id == 0) {
//            System.out.println(sharedData.uuidCounter);
//            System.out.println(sharedData.titleCounter);
//        }

        // second iteration
        try (Scanner myReader1 = new Scanner(new File(config.fisier_articole))) {
            myReader1.nextLine(); // go over N_FILES
            for (int j = 0; j < start; j++) {
                myReader1.nextLine();
            }
            for (int j = start; j < end; j++) {
                String fileName = myReader1.nextLine();
                File f = new File(config.base, fileName);

                Article[] articles = sharedData.mapper.readValue(f, Article[].class);
                for (Article a : articles) {
                    int uuidAppearences = sharedData.uuidCounter.get(a.uuid);
                    int titleAppearences = sharedData.titleCounter.get(a.title);

                    if (uuidAppearences > 1 || titleAppearences > 1) {
                        continue;
                    }

                    sharedData.uniqueArticles.incrementAndGet();
                    sharedData.languageCount.computeIfAbsent(a.language, k -> new AtomicInteger(0)).incrementAndGet();
                    sharedData.authorCount.computeIfAbsent(a.author, k -> new AtomicInteger(0)).incrementAndGet();

                    for (String c : a.categories) {
                        sharedData.categoryCount.computeIfAbsent(c, k -> new AtomicInteger(0)).incrementAndGet();
                        sharedData.categories.computeIfAbsent(c, key -> new ConcurrentSkipListSet<>()).add(a.uuid);
                        // if category doesnt exist, make it - lexicographic order by default, no need for custom comparator
                    }
                    sharedData.languages.computeIfAbsent(a.language, key -> new ConcurrentSkipListSet<>()).add(a.uuid);

                    if ("english".equals(a.language)) {
                        processKeywords(a.text, localWordCount);
                    }

                    sharedData.finalArticles.add(new ArticleHeader(a.uuid, a.published, a.url));
                }
            }
            for (var entry : localWordCount.entrySet()) {
                sharedData.keywordCount
                        .computeIfAbsent(entry.getKey(), k -> new AtomicInteger(0))
                        .addAndGet(entry.getValue());
            }
        } catch (FileNotFoundException e) {
            Tema1.printLog(e.toString());
        } catch (StreamReadException e) {
            throw new RuntimeException(e);
        } catch (DatabindException e) {
            throw new RuntimeException(e);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }


        // third phase
        try {
            sharedData.barrier.await();
        } catch (BrokenBarrierException | InterruptedException e){
            Tema1.printLog(e.toString());
        }

        if (id == 0) {
            writeAllOutputs();
        }

    }

    private void processKeywords(String text, Map<String, Integer> localWordCount) {
        String normalized = text.toLowerCase();
        String[] words = normalized.split("\\s+");
        HashSet<String> localWords = new HashSet<>();

        for (String word : words) {
            // delete all non-letter characters
            String sanitizedWord = word.replaceAll("[^a-z]", "");
            if (sanitizedWord.isEmpty()) {
                continue;
            }
            if (sharedData.englishLinkingWords.contains(sanitizedWord) ||
                localWords.contains(sanitizedWord)) {
                continue;
            }
            localWords.add(sanitizedWord);
            localWordCount.merge(sanitizedWord, 1, Integer::sum);
//            sharedData.keywordCount.
//                    computeIfAbsent(sanitizedWord, k -> new AtomicInteger(0)).incrementAndGet();
        }
    }

    private void writeAllOutputs() {
        // categories
        try {
            Scanner sc = new Scanner(new File(config.base, config.categories_file));
            int nr_categories = Integer.parseInt(sc.nextLine());
            for (int i = 0; i < nr_categories; i++) {
                String category = sc.nextLine().trim();
                if (sharedData.categories.containsKey(category)) {
                    String categoryFileName = normalizeCategory(category);
                    FileWriter fileWriter = new FileWriter(new File(categoryFileName));
                    var uuids = sharedData.categories.get(category);
                    for (String uuid : uuids) {
                        fileWriter.write(uuid);
                        fileWriter.write("\n");
                    }
                    fileWriter.close();
                }
            }
        } catch (FileNotFoundException e) {
            Tema1.printLog(e.toString());
        } catch (IOException e) {
            Tema1.printLog(e.toString());
        }

        // languages
        try {
            Scanner sc = new Scanner(new File(config.base, config.languages_file));
            int nr_languages = Integer.parseInt(sc.nextLine());
            for (int i = 0; i < nr_languages; i++) {
                String language = sc.nextLine().trim();
                if (sharedData.languages.containsKey(language)) {
                    String languageFileName = language + ".txt";
                    FileWriter fileWriter = new FileWriter(new File(languageFileName));
                    var uuids = sharedData.languages.get(language);
                    for (String uuid : uuids) {
                        fileWriter.write(uuid);
                        fileWriter.write("\n");
                    }
                    fileWriter.close();
                }
            }
        } catch (FileNotFoundException e) {
            Tema1.printLog(e.toString());
        } catch (IOException e) {
            Tema1.printLog(e.toString());
        }

        // all articles
        try {
            FileWriter fileWriter = new FileWriter(new File("all_articles.txt"));
            for (ArticleHeader ah : sharedData.finalArticles) {
                fileWriter.write(ah.uuid + " " + ah.published);
                fileWriter.write("\n");
            }
            fileWriter.close();
        } catch (IOException e) {
            Tema1.printLog(e.toString());
        }

        // sort keywordCount descending by value and ascending by key (if equal values)
        List<Map.Entry<String, AtomicInteger>> keywordCountList = new ArrayList<>(sharedData.keywordCount.entrySet());
        keywordCountList.sort(
                Comparator
                        .comparingInt((Map.Entry<String, AtomicInteger> e) -> e.getValue().get())
                        .reversed()
                        .thenComparing(Map.Entry::getKey)
        );
        // keywords_count
        try {
            FileWriter fileWriter = new FileWriter(new File("keywords_count.txt"));

            for (var keyword : keywordCountList) {
                fileWriter.write(keyword.getKey() + " " + keyword.getValue().get() + "\n");
            }

            fileWriter.close();
        } catch (IOException e) {
            Tema1.printLog(e.toString());
        }

        // reports
        try {
            FileWriter fileWriter = new FileWriter(new File("reports.txt"));

            int unique = sharedData.uniqueArticles.get();
            int total = sharedData.totalArticles.get();
            int duplicated = total - unique;

            String best_author = null;
            int best_author_count = -1;
            for (var entry : sharedData.authorCount.entrySet()) {
                int author_count = entry.getValue().get();
                if (author_count >= best_author_count) {
                    if (author_count > best_author_count) {
                        best_author = entry.getKey();
                        best_author_count = author_count;
                    }
                    else if (entry.getKey().compareTo(best_author) < 0) {
                        best_author = entry.getKey();
                        best_author_count = author_count;
                    }
                }
            }

            String best_language = null;
            int best_language_count = -1;
            for (var entry : sharedData.languageCount.entrySet()) {
                int language_count = entry.getValue().get();
                if (language_count >= best_language_count) {
                    if (language_count > best_language_count) {
                        best_language = entry.getKey();
                        best_language_count = language_count;
                    }
                    else if (entry.getKey().compareTo(best_language) < 0) {
                        best_language = entry.getKey();
                        best_language_count = language_count;
                    }
                }
            }

            String best_category = null;
            int best_category_count = -1;
            for (var entry : sharedData.categoryCount.entrySet()) {
                int category_count = entry.getValue().get();
                if (category_count >= best_category_count) {
                    if (category_count > best_category_count) {
                        best_category = entry.getKey();
                        best_category_count = category_count;
                    }
                    else if (entry.getKey().compareTo(best_category) < 0) {
                        best_category = entry.getKey();
                        best_category_count = category_count;
                    }
                }
            }
            ArticleHeader ah = sharedData.finalArticles.getFirst();
            String top_keyword = keywordCountList.getFirst().getKey();
            int top_keyword_count = keywordCountList.getFirst().getValue().get();
            String bestCategoryNiceAndPretty = best_category.replace(",", "").trim().
                    replaceAll("\\s+", "_");

            fileWriter.write("duplicates_found - " + duplicated + "\n");
            fileWriter.write("unique_articles - " + unique + "\n");
            fileWriter.write("best_author - " + best_author + " " + best_author_count + "\n");
            fileWriter.write("top_language - " + best_language + " " + best_language_count + "\n");
            fileWriter.write("top_category - " + bestCategoryNiceAndPretty + " " + best_category_count + "\n");
            fileWriter.write("most_recent_article - " + ah.published + " " + ah.url + "\n");
            fileWriter.write("top_keyword_en - " + top_keyword + " " + top_keyword_count + "\n");

            fileWriter.close();
        } catch (IOException e) {
            Tema1.printLog(e.toString());
        }
    }

    private String normalizeCategory(String category) {
        String normalized = category.replace(",", "");
        normalized = normalized.trim();
        normalized = normalized.replaceAll("\\s+", "_");
        return normalized + ".txt";
    }
}
