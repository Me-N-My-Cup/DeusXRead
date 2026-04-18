package com.asmodeus.deusxread.source;

import com.asmodeus.deusxread.model.Chapter;
import com.asmodeus.deusxread.model.NovelResult;
import java.util.ArrayList;
import java.util.List;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

public class FreeWebNovelSource implements Source {

    private static final String USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36";
    private static final String REFERER = "https://freewebnovel.com/";

    @Override
    public String getSourceName() {
        return "FreeWebNovel";
    }

    @Override
    public List<NovelResult> search(String query) {
        List<NovelResult> results = new ArrayList<>();
        try {
            String searchUrl = "https://freewebnovel.com/search?searchkey=" + query.replace(" ", "+");

            Document doc = Jsoup.connect(searchUrl)
                    .userAgent(USER_AGENT)
                    .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,image/avif,image/webp,*/*;q=0.8")
                    .header("Referer", REFERER)
                    .timeout(15000)
                    .get();

            Elements items = doc.select(".list-novel .row, .li-row, .item");

            for (Element item : items) {
                // Ensure it's a novel link, typically contains /novel/
                Element linkElement = item.select("h3.tit a, .tit a, a.tit, .title a").first();
                if (linkElement == null) continue;
                
                String novelUrl = linkElement.absUrl("href");
                if (novelUrl.isEmpty() || !novelUrl.contains("/novel/")) continue;

                String title = linkElement.attr("title");
                if (title == null || title.isEmpty()) title = linkElement.text();
                if (title == null || title.isEmpty()) continue;

                Element img = item.select(".pic img, img").first();
                String coverUrl = "";
                if (img != null) {
                    coverUrl = img.hasAttr("data-src") ? img.absUrl("data-src") : img.absUrl("src");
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
                    .header("Referer", REFERER)
                    .timeout(15000)
                    .get();

            Elements links = doc.select(".m-newest2 ul li a, .chapter-list a, .list-chapter a");
            for (Element link : links) {
                String title = link.attr("title");
                if (title.isEmpty()) title = link.text();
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
                    .header("Referer", REFERER)
                    .timeout(15000)
                    .get();

            Element content = doc.select(".txtc, #article, .detail-kan, .chapter-content, .read-content, .txt").first();

            if (content != null) {
                content.select("script, style, .ads, .navigation, .top-bar").remove();
                return content.html();
            }
            
            return "Content not found.";
        } catch (Exception e) {
            e.printStackTrace();
            return "Error loading content: " + e.getMessage();
        }
    }
}
