package com.asmodeus.deusxread.source;

import com.asmodeus.deusxread.model.Chapter;
import com.asmodeus.deusxread.model.NovelResult;
import java.util.ArrayList;
import java.util.List;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

public class ScribbleHubSource implements Source {

    private static final String USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36";
    private static final String BASE_URL = "https://www.scribblehub.com";

    @Override
    public String getSourceName() {
        return "Scribble Hub";
    }

    @Override
    public List<NovelResult> search(String query) {
        List<NovelResult> results = new ArrayList<>();
        try {
            String searchUrl = BASE_URL + "/?s=" + query.replace(" ", "+") + "&post_type=fictionposts";

            Document doc = Jsoup.connect(searchUrl)
                    .userAgent(USER_AGENT)
                    .timeout(15000)
                    .get();

            Elements items = doc.select(".search_main_box");

            for (Element item : items) {
                Element linkElement = item.select(".search_title a").first();
                if (linkElement == null) continue;
                
                String novelUrl = linkElement.absUrl("href");
                String title = linkElement.text();

                Element img = item.select(".search_img img").first();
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

            Elements links = doc.select(".toc_a");

            for (Element link : links) {
                String title = link.text();
                String url = link.absUrl("href");
                if (!url.isEmpty()) {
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

            Element content = doc.select("#chp_raw, .chapter-content").first();

            if (content != null) {
                content.select("script, style, .ads, .wi_author_notes").remove();
                return content.html();
            }
            
            return "Content not found.";
        } catch (Exception e) {
            e.printStackTrace();
            return "Error loading content: " + e.getMessage();
        }
    }
}
