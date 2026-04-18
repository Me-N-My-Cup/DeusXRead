package com.asmodeus.deusxread.source;

import com.asmodeus.deusxread.model.Chapter;
import com.asmodeus.deusxread.model.NovelResult;
import java.util.ArrayList;
import java.util.List;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

public class RoyalRoadSource implements Source {

    private static final String USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36";
    private static final String BASE_URL = "https://www.royalroad.com";

    @Override
    public String getSourceName() {
        return "Royal Road";
    }

    @Override
    public List<NovelResult> search(String query) {
        List<NovelResult> results = new ArrayList<>();
        try {
            String searchUrl = BASE_URL + "/fictions/search?title=" + query.replace(" ", "+");

            Document doc = Jsoup.connect(searchUrl)
                    .userAgent(USER_AGENT)
                    .timeout(15000)
                    .get();

            Elements items = doc.select(".fiction-list-item");

            for (Element item : items) {
                Element linkElement = item.select(".fiction-title a").first();
                if (linkElement == null) continue;
                
                String novelUrl = linkElement.absUrl("href");
                String title = linkElement.text();

                Element img = item.select("img").first();
                String coverUrl = "";
                if (img != null) {
                    coverUrl = img.absUrl("src");
                }

                results.add(new NovelResult(title, novelUrl, coverUrl));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return results;
    }

    @Override
    public List<Chapter> getChapters(String novelUrl) {
        List<Chapter> chapters = new ArrayList<>();
        try {
            Document doc = Jsoup.connect(novelUrl)
                    .userAgent(USER_AGENT)
                    .timeout(15000)
                    .get();

            Elements links = doc.select("#chapters tbody tr[data-url] a");
            if (links.isEmpty()) {
                links = doc.select(".chapter-row a");
            }

            for (Element link : links) {
                String title = link.text();
                String url = link.absUrl("href");
                if (!url.isEmpty() && url.contains("/chapter/")) {
                    chapters.add(new Chapter(title, url));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return chapters;
    }

    @Override
    public String getChapterContent(String chapterUrl) {
        try {
            Document doc = Jsoup.connect(chapterUrl)
                    .userAgent(USER_AGENT)
                    .timeout(15000)
                    .get();

            Element content = doc.select(".chapter-inner, .chapter-content").first();

            if (content != null) {
                content.select("script, style, .ads, .navigation, .portlet").remove();
                return content.html();
            }
            
            return "Content not found.";
        } catch (Exception e) {
            e.printStackTrace();
            return "Error loading content: " + e.getMessage();
        }
    }
}
