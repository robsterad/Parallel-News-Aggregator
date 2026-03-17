import java.io.File;
import java.io.FileNotFoundException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentSkipListSet;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.atomic.AtomicInteger;
import com.fasterxml.jackson.databind.ObjectMapper;


public class SharedData {
    private Config config;

    public ConcurrentHashMap<String, Integer> uuidCounter;
    public ConcurrentHashMap<String, Integer> titleCounter;
//    Set<String> blacklistedUUIDs;
    public ObjectMapper mapper;

    public CyclicBarrier firstIteration;
    public CyclicBarrier barrier;

    public AtomicInteger uniqueArticles = new AtomicInteger(0);
    public AtomicInteger totalArticles = new AtomicInteger(0);

    public final ConcurrentHashMap<String, AtomicInteger> authorCount = new ConcurrentHashMap<>();
    public final ConcurrentHashMap<String, AtomicInteger> languageCount = new ConcurrentHashMap<>();
    public final ConcurrentHashMap<String, AtomicInteger> categoryCount = new ConcurrentHashMap<>();
    public final ConcurrentHashMap<String, AtomicInteger> keywordCount = new ConcurrentHashMap<>();

    public ConcurrentSkipListSet<ArticleHeader> finalArticles;
    public ConcurrentHashMap<String, ConcurrentSkipListSet<String>> categories;
    public ConcurrentHashMap<String, ConcurrentSkipListSet<String>> languages;

    public final HashSet<String> englishLinkingWords;

    public SharedData(Config config) {
        this.config = config;

        uuidCounter = new ConcurrentHashMap<>();
        titleCounter = new ConcurrentHashMap<>();
//        blacklistedUUIDs = ConcurrentHashMap.newKeySet();
        mapper = new ObjectMapper();

        firstIteration = new CyclicBarrier(config.P);
        barrier = new CyclicBarrier(config.P);

        finalArticles = new ConcurrentSkipListSet<>(Comparator.comparing( (ArticleHeader a) -> a.published ).
                reversed().thenComparing(a -> a.uuid));

        categories = new ConcurrentHashMap<>();
        languages = new ConcurrentHashMap<>();

        englishLinkingWords = new HashSet<String>();
        try (Scanner myReader1 = new Scanner(new File(config.base, config.english_linking_words_file))) {
            int linkingWords = Integer.parseInt(myReader1.nextLine());
            for (int i = 0; i < linkingWords; i++) {
                String word = myReader1.nextLine().trim();
                englishLinkingWords.add(word);
            }
        } catch (FileNotFoundException e) {
            Tema1.printLog(e.toString());
        }
    }
}
