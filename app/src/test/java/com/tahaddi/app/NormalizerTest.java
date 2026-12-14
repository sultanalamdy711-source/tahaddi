package com.tahaddi.app;

import static org.junit.Assert.assertEquals;

import java.util.Arrays;
import java.util.Collections;
import org.junit.Test;

public class NormalizerTest {

    @Test public void removesDiacriticsAndTatweel() {
        assertEquals("محمد", Normalizer.normalize("مُحَمَّدٌ"));
        assertEquals("محمد", Normalizer.normalize("مـــحـــمـــد"));
    }

    @Test public void unifiesAlef() {
        assertEquals(Normalizer.normalize("ابراهيم"), Normalizer.normalize("إبراهيم"));
        assertEquals(Normalizer.normalize("امين"), Normalizer.normalize("أمين"));
        assertEquals(Normalizer.normalize("اسراء"), Normalizer.normalize("آسراء"));
    }

    @Test public void unifiesYaaAndTaa() {
        assertEquals(Normalizer.normalize("موسي"), Normalizer.normalize("موسى"));
        assertEquals(Normalizer.normalize("مكه"), Normalizer.normalize("مكة"));
    }

    @Test public void removesDefiniteArticle() {
        assertEquals("مدينه", Normalizer.normalize("المدينة"));
        assertEquals("مدينه", Normalizer.normalize("مدينة"));
    }

    @Test public void keepsShortWordsStartingWithAlLam() {
        assertEquals("الم", Normalizer.normalize("الم"));
    }

    @Test public void trimsAndCollapsesSpaces() {
        assertEquals("غزوه بدر", Normalizer.normalize("   غزوة    بدر  "));
    }

    @Test public void removesPunctuation() {
        assertEquals("غزوه بدر", Normalizer.normalize("غزوة، بدر؟"));
    }

    @Test public void convertsIndicDigits() {
        assertEquals("114", Normalizer.normalize("١١٤"));
        assertEquals("5", Normalizer.normalize("۵"));
    }

    @Test public void exactMatchIsCorrect() {
        assertEquals(Normalizer.Result.CORRECT, Normalizer.compare("المَدينة", "مدينة"));
    }

    @Test public void oneTypoOnLongWordIsClose() {
        assertEquals(Normalizer.Result.CLOSE, Normalizer.compare("استغفرالله", "استغفارالله"));
        assertEquals(Normalizer.Result.CLOSE, Normalizer.compare("سبحان الله وبحمدك", "سبحان الله وبحمده"));
    }

    @Test public void shortWordTypoIsWrong() {
        assertEquals(Normalizer.Result.WRONG, Normalizer.compare("بدل", "بدر"));
        assertEquals(Normalizer.Result.WRONG, Normalizer.compare("احد", "احب"));
    }

    @Test public void twoTyposIsWrong() {
        assertEquals(Normalizer.Result.WRONG, Normalizer.compare("استغفرالل", "استغفارالله"));
    }

    @Test public void differentWordCountIsWrong() {
        assertEquals(Normalizer.Result.WRONG, Normalizer.compare("غزوه", "غزوه بدر"));
    }

    @Test public void emptyIsWrong() {
        assertEquals(Normalizer.Result.WRONG, Normalizer.compare("   ", "مكة"));
    }

    @Test public void checkPicksBestOfAccepted() {
        assertEquals(Normalizer.Result.CORRECT,
                Normalizer.check("المدينة المنورة", Arrays.asList("مكة", "المدينه المنوره")));
        assertEquals(Normalizer.Result.WRONG,
                Normalizer.check("القدس", Collections.singletonList("مكة")));
    }

    @Test public void levenshteinBasics() {
        assertEquals(0, Normalizer.levenshtein("abc", "abc"));
        assertEquals(1, Normalizer.levenshtein("abc", "abd"));
        assertEquals(3, Normalizer.levenshtein("", "abc"));
    }
}
