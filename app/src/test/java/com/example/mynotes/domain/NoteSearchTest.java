package com.example.mynotes.domain;

import static com.example.mynotes.testutil.Fixtures.NOW;
import static com.example.mynotes.testutil.Fixtures.note;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.example.mynotes.data.local.entity.NoteEntity;
import com.example.mynotes.domain.model.NoteQuery;
import com.example.mynotes.domain.usecase.NoteSearch;
import com.example.mynotes.domain.usecase.Tags;
import com.example.mynotes.domain.usecase.TextMatcher;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class NoteSearchTest {

    private List<NoteEntity> sample() {
        NoteEntity a = note(1, "Đạo hàm cơ bản", "Công thức đạo hàm của hàm hợp", NOW - 3000);
        a.subjectId = 100L;
        a.tags = "ôn thi, chương 2";
        NoteEntity b = note(2, "Lịch sử Việt Nam", "Triều Nguyễn và cải cách", NOW - 1000);
        b.subjectId = 200L;
        b.tags = "đọc thêm";
        NoteEntity c = note(3, "Tích phân", "Tích phân từng phần, ĐẠO HÀM ngược", NOW - 2000);
        c.subjectId = 100L;
        NoteEntity archived = note(4, "Đạo hàm (cũ)", "", NOW);
        archived.archivedAt = NOW;
        return Arrays.asList(a, b, c, archived);
    }

    private List<Long> ids(List<NoteEntity> notes) {
        List<Long> result = new ArrayList<>();
        for (NoteEntity n : notes) result.add(n.id);
        return result;
    }

    @Test
    public void noQuery_returnsActiveNotes_sortedByUpdatedDesc() {
        assertEquals(Arrays.asList(2L, 3L, 1L), ids(NoteSearch.apply(sample(), NoteQuery.DEFAULT)));
    }

    @Test
    public void search_matchesTitleOrContent_caseAndAccentInsensitive() {
        assertEquals(Arrays.asList(3L, 1L), ids(NoteSearch.apply(sample(), NoteQuery.DEFAULT.withText("dao ham"))));
        assertEquals(Arrays.asList(3L, 1L), ids(NoteSearch.apply(sample(), NoteQuery.DEFAULT.withText("ĐẠO HÀM"))));
        assertEquals(Arrays.asList(2L), ids(NoteSearch.apply(sample(), NoteQuery.DEFAULT.withText("nguyen"))));
    }

    @Test
    public void search_allKeywordsMustMatch() {
        assertEquals(Arrays.asList(1L), ids(NoteSearch.apply(sample(), NoteQuery.DEFAULT.withText("đạo hàm hợp"))));
    }

    @Test
    public void filter_bySubject() {
        assertEquals(Arrays.asList(3L, 1L), ids(NoteSearch.apply(sample(), NoteQuery.DEFAULT.withSubject(100L))));
    }

    @Test
    public void filter_byTag_caseInsensitive() {
        assertEquals(Arrays.asList(1L), ids(NoteSearch.apply(sample(), NoteQuery.DEFAULT.withTag("Ôn Thi"))));
    }

    @Test
    public void filter_archivedShowsOnlyArchived() {
        assertEquals(Arrays.asList(4L), ids(NoteSearch.apply(sample(), NoteQuery.DEFAULT.withArchived(true))));
        assertEquals(1, NoteSearch.countInMode(sample(), true));
        assertEquals(3, NoteSearch.countInMode(sample(), false));
    }

    @Test
    public void noMatch_returnsEmpty_andDoesNotMutateInput() {
        List<NoteEntity> input = sample();
        List<Long> before = ids(input);
        assertTrue(NoteSearch.apply(input, NoteQuery.DEFAULT.withText("hóa học")).isEmpty());
        assertEquals(before, ids(input));
    }

    @Test
    public void tags_parseNormalizesAndDedupes() {
        assertEquals(Arrays.asList("toán", "ôn thi", "chương 2"), Tags.parse(" toán, #ôn thi;; Toán ,\nchương 2,"));
        assertEquals("toán, ôn thi", Tags.normalize("toán,ôn thi"));
        assertTrue(Tags.hasTag("toán, ôn thi", null));
        assertFalse(Tags.hasTag("toán", "lý"));
    }

    @Test
    public void tags_collectSortedDistinct() {
        assertEquals(Arrays.asList("chương 2", "đọc thêm", "ôn thi"),
                Tags.collect(Arrays.asList("ôn thi, chương 2", "Ôn thi", "đọc thêm")));
    }

    @Test
    public void textMatcher_fold() {
        assertEquals("dai so tuyen tinh", TextMatcher.fold("Đại Số Tuyến Tính"));
        assertTrue(TextMatcher.keywords("   ").isEmpty());
    }
}
