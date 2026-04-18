package com.asmodeus.deusxread.source;

import com.asmodeus.deusxread.model.Chapter;
import com.asmodeus.deusxread.model.NovelResult;
import java.util.List;

public interface Source {
    String getSourceName();
    List<NovelResult> search(String query);
    String getChapterContent(String chapterUrl);
    List<Chapter> getChapters(String novelUrl);
}
