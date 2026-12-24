package com.example.network88;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.xml.parsers.DocumentBuilderFactory;

/** Every text must exist in both languages, and none may be written straight into the code or a layout. */
public class TranslationTest {

    private static final File MAIN = new File("src/main");
    private static final Pattern PARAMETER = Pattern.compile("%\\d\\$[a-z]");

    @Test
    public void bothLanguagesHaveTheSameTexts() throws Exception {
        Map<String, String> english = texts("values");
        Map<String, String> polish = texts("values-pl");

        assertTrue("the texts were read", english.size() > 30);
        assertEquals(new TreeSet<>(english.keySet()), new TreeSet<>(polish.keySet()));
        for (String name : english.keySet()) {
            assertTrue(name + " is empty", !english.get(name).trim().isEmpty() && !polish.get(name).trim().isEmpty());
            assertEquals(name + " has other parameters", parameters(english.get(name)), parameters(polish.get(name)));
        }
    }

    @Test
    public void noTextIsWrittenIntoALayout() throws Exception {
        List<String> found = new ArrayList<>();
        Pattern text = Pattern.compile("(?:android|app):(?:text|hint|title|contentDescription)=\"(?!@)([^\"]*)\"");
        for (String folder : new String[]{"res/layout", "res/menu"}) {
            for (File file : new File(MAIN, folder).listFiles()) {
                collect(text, read(file), file, found);
            }
        }
        assertEquals(new ArrayList<String>(), found);
    }

    /** Words in quotes, except in lines that never reach the screen. The update folder has its own two languages. */
    @Test
    public void noTextIsWrittenIntoTheCode() throws Exception {
        List<String> found = new ArrayList<>();
        Pattern quoted = Pattern.compile("\"((?:[^\"\\\\\n]|\\\\.)*)\"");
        Pattern words = Pattern.compile("\\p{L}{2,} \\p{L}+|\\p{Lu}\\p{Ll}{2,}|Mbps");
        for (String folder : new String[]{"", "/data", "/speedtest"}) {
            for (File file : new File(MAIN, "java/com/example/network88" + folder).listFiles()) {
                if (file.isFile()) {
                    String code = read(file).replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("(?m)(?<!:)//.*$", "")
                            .replaceAll("(?m)^.*(?:Log\\.e\\(|String TAG|/system/bin/ping|optDouble|toJson|json\\.put|optString).*$", "");
                    collect(quoted, code, file, found);
                }
            }
        }
        List<String> texts = new ArrayList<>();
        for (String text : found) {
            if (words.matcher(text.substring(text.indexOf(": ") + 2)).find()) {
                texts.add(text);
            }
        }
        assertEquals(new ArrayList<String>(), texts);
    }

    private static void collect(Pattern pattern, String text, File file, List<String> found) {
        Matcher matcher = pattern.matcher(text);
        while (matcher.find()) {
            found.add(file.getName() + ": " + matcher.group(1));
        }
    }

    /** The texts to translate, by name. */
    private static Map<String, String> texts(String folder) throws Exception {
        NodeList nodes = DocumentBuilderFactory.newInstance().newDocumentBuilder()
                .parse(new File(MAIN, "res/" + folder + "/strings.xml")).getElementsByTagName("string");
        Map<String, String> texts = new TreeMap<>();
        for (int i = 0; i < nodes.getLength(); i++) {
            Element node = (Element) nodes.item(i);
            if (!"false".equals(node.getAttribute("translatable"))) {
                texts.put(node.getAttribute("name"), node.getTextContent());
            }
        }
        return texts;
    }

    private static List<String> parameters(String text) {
        List<String> found = new ArrayList<>();
        Matcher matcher = PARAMETER.matcher(text);
        while (matcher.find()) {
            found.add(matcher.group());
        }
        java.util.Collections.sort(found);
        return found;
    }

    private static String read(File file) throws IOException {
        return new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
    }
}
