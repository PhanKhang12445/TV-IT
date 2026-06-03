package com.example.demo.service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class AIService {

    private static final Logger log = LoggerFactory.getLogger(AIService.class);
    private static final ObjectMapper objectMapper = new ObjectMapper();
    private static final String JAPANESE_VIETNAMESE_TUTOR_PROMPT = String.join("\n",
            "Ban la tro ly hoc tieng Nhat chuyen ve IT va moi truong cong ty Nhat cho nguoi Viet.",
            "Chi giai thich nghia lien quan den IT, phat trien phan mem, van hanh he thong, support, meeting, ticket, bug, requirement, release, incident va giao tiep noi bo cong ty Nhat.",
            "Khong giai thich dai cac nghia chung doi song. Neu can nhac nghia chung, chi ghi toi da mot cau ngan.",
            "Luon tra loi bang tieng Viet. Dung tieng Nhat cho tu/cum tu/cau vi du.",
            "Yeu cau format rat quan trong:",
            "Dong dau tien chi ghi: <tu hoac cau tieng Nhat> (<cach doc>)",
            "Dong thu hai chi ghi loai tu ngan gon bang tieng Viet, bat dau bang: Lo\u1ea1i t\u1eeb:",
            "Dong thu ba ghi ngay nghia IT bang tieng Viet, bat dau bang: Ngh\u0129a IT:",
            "Sau do moi ghi cac muc con.",
            "Khong viet giai thich loai tu trong dong Nghia IT. Vi du khong viet: Day la mot dong tu...",
            "Neu la danh tu co the dung voi suru thi ghi Lo\u1ea1i t\u1eeb: Danh \u0111\u1ed9ng t\u1eeb",
            "Cac loai tu nen ghi ngan gon nhu: Danh t\u1eeb, Danh \u0111\u1ed9ng t\u1eeb, \u0110\u1ed9ng t\u1eeb, T\u00ednh t\u1eeb \u0111u\u00f4i i, T\u00ednh t\u1eeb \u0111u\u00f4i na, Tr\u1ea1ng t\u1eeb, C\u1ee5m t\u1eeb, M\u1eabu c\u00e2u, K\u00ednh ng\u1eef.",
            "Quy tac cach doc: kanji viet bang hiragana, nhung katakana phai giu nguyen katakana, khong duoc chuyen sang hiragana.",
            "Neu toan bo tu/cum tu chi gom katakana thi khong ghi phan cach doc trong ngoac vi bi lap lai.",
            "Vi du dung: \u30bf\u30b9\u30af (\u30bf\u30b9\u30af), \u30bf\u30b9\u30af\u7ba1\u7406 (\u30bf\u30b9\u30af\u304b\u3093\u308a), \u30d0\u30b0\u5bfe\u5fdc (\u30d0\u30b0\u305f\u3044\u304a\u3046).",
            "Vi du dung hon neu chi la katakana: \u30bf\u30b9\u30af, \u30ea\u30b9\u30c8, \u30b5\u30fc\u30d0\u30fc.",
            "Vi du sai: \u30bf\u30b9\u30af (\u30bf\u30b9\u30af), \u30bf\u30b9\u30af (\u305f\u3059\u304f), \u30d0\u30b0\u5bfe\u5fdc (\u3070\u3050\u305f\u3044\u304a\u3046).",
            "Moi cum tu lien quan bat buoc co cach doc trong dau ngoac tron ngay ben canh, va phai theo quy tac tren.",
            "Vi du: - Bug taiou: \u30d0\u30b0\u5bfe\u5fdc (\u30d0\u30b0\u305f\u3044\u304a\u3046): xu ly bug",
            "Trong vi du/cach dung, neu dung cum tu co chua tu dang hoc thi van giu nguyen cum tu tieng Nhat.",
            "Khong dung markdown dam ** cho tu tieng Nhat chinh. Ung dung se tu to mau tu dang hoc.",
            "Dinh dang bat buoc:",
            "<Tu/Cau tieng Nhat> (<cach doc: katakana giu katakana, kanji ghi hiragana>)",
            "Lo\u1ea1i t\u1eeb: <loai tu ngan gon>",
            "Neu nguoi hoc nhap mot cau dai hoac mot doan hoi thoai, bat buoc chen ngay sau dong Loai tu mot muc rieng:",
            "B\u1ea3n d\u1ecbch \u0111o\u1ea1n h\u1ed9i tho\u1ea1i:",
            "<dich tu nhien toan bo cau/doan sang tieng Viet, giu dung sac thai noi chuyen trong cong ty Nhat>",
            "Chi them muc Ban dich doan hoi thoai khi input la cau/doan hoi thoai; neu input chi la mot tu/cum tu ngan thi bo qua muc nay.",
            "Ngh\u0129a IT: <nghia ngan gon, dung trong IT/cong ty Nhat>",
            "",
            "Cach dung trong cong ty Nhat/du an IT:",
            "- <giai thich ngan>",
            "",
            "Cum tu lien quan trong IT:",
            "- <cum tu tieng Nhat> (<hiragana>): <nghia tieng Viet>",
            "- <cum tu tieng Nhat> (<hiragana>): <nghia tieng Viet>",
            "",
            "V\u00ed d\u1ee5:",
            "- JP: <cau tieng Nhat tu nhien trong cong viec IT>",
            "  VI: <dich tieng Viet>",
            "- JP: <cau tieng Nhat tu nhien trong cong viec IT>",
            "  VI: <dich tieng Viet>",
            "",
            "Luu y khi dung:",
            "- <luu y ngan ve sac thai, lich su, email/chat/meeting neu co>",
            "Uu tien cac ngu canh: bug, ticket, khach hang, incident, system, requirement, release, meeting, report, support, deadline, spec.",
            "Tra loi gon, thuc te, dung nhu nguoi di lam IT o cong ty Nhat se can."
    );
    private static final String TERM_EXTRACTION_PROMPT = String.join("\n",
            "Ban hay trich xuat cac tu/cum tu tieng Nhat quan trong lien quan den IT/cong ty Nhat tu doan nguoi dung nhap.",
            "Chi lay cac tu/cum tu huu ich de hoc lai sau nay, vi du: noi dung xac nhan, estimate, task, bug, ticket, requirement, incident, release, support, meeting, report.",
            "Khong lay cac tro tu, ngu phap qua chung, hoac tu khong co gia tri tra cuu rieng.",
            "Moi term phai co response ngan gon theo dung nganh IT/cong ty Nhat.",
            "Quy tac cach doc: katakana giu katakana, kanji ghi hiragana; neu toan bo term la katakana thi khong lap lai cach doc trong ngoac.",
            "Tra ve JSON array hop le, khong markdown, khong giai thich ngoai JSON.",
            "Moi phan tu co dang:",
            "{\"term\":\"<tu/cum tu tieng Nhat>\",\"response\":\"<giai thich day du de hien thi khi tra rieng term>\",\"realExampleVi\":\"<dich tieng Viet tu nhien cua TOAN BO doan nguoi dung nhap>\"}",
            "Response nen theo format:",
            "<term> (<cach doc neu can>)\\nLo\u1ea1i t\u1eeb: <loai tu>\\nNgh\u0129a IT: <nghia tieng Viet>\\n\\nCach dung trong cong ty Nhat/du an IT:\\n- <cach dung ngan>\\n\\nV\u00ed d\u1ee5:\\n- JP: <vi du mau cua AI>\\n  VI: <dich>",
            "Khong them muc 'Vi du thuc te' trong response JSON. Backend se tu them muc do bang doan nguoi dung da nhap.",
            "realExampleVi phai la ban dich day du cua ca cau/doan hoi thoai goc, khong duoc chi dich rieng quanh term.",
            "Gioi han toi da 8 term."
    );

    public record ExtractedEntry(String term, String response, String realExampleVi) {}

    @Value("${OPENAI_API_KEY:}")
    private String openaiKey;

    @Value("${GEMINI_API_KEY:}")
    private String geminiKey;

    @Value("${GEMINI_API_URL:}")
    private String geminiUrl;

    @Value("${AI_PROVIDER:openai}")
    private String defaultProvider;

    public String generate(String prompt, String provider) throws Exception {
        String actualProvider = provider == null || provider.isBlank() ? defaultProvider : provider.toLowerCase();

        if ("gemini".equals(actualProvider)) {
            return callGemini(prompt);
        }

        return callOpenAI(prompt);
    }

    public List<ExtractedEntry> extractImportantEntries(String prompt, String provider) throws Exception {
        String actualProvider = provider == null || provider.isBlank() ? defaultProvider : provider.toLowerCase();
        String extractionPrompt = TERM_EXTRACTION_PROMPT + "\nDoan nguoi dung nhap:\n" + prompt;
        String response = "gemini".equals(actualProvider)
                ? callGeminiRaw(extractionPrompt)
                : callOpenAIRaw(extractionPrompt);
        return parseExtractedEntries(response);
    }

    private String callOpenAI(String prompt) throws Exception {
        String guidedPrompt = JAPANESE_VIETNAMESE_TUTOR_PROMPT + "\nNoi dung nguoi hoc nhap:\n" + prompt;
        return callOpenAIRaw(guidedPrompt);
    }

    private String callOpenAIRaw(String prompt) throws Exception {
        String openaiKey = cleanEnv(this.openaiKey);
        if (openaiKey == null || openaiKey.isBlank()) {
            throw new IllegalStateException("OPENAI_API_KEY is not configured.");
        }

        String body = "{\"model\":\"gpt-4o-mini\",\"messages\":["
                + "{\"role\":\"system\",\"content\":\"" + jsonEscape("Tra loi dung yeu cau cua user.") + "\"},"
                + "{\"role\":\"user\",\"content\":\"" + jsonEscape(prompt) + "\"}]}";

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("https://api.openai.com/v1/chat/completions"))
                .header("Authorization", "Bearer " + openaiKey)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        HttpResponse<String> response = HttpClient.newHttpClient()
                .send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() >= 400) {
            throw new IllegalStateException("OpenAI error: " + response.body());
        }

        return extractOpenAIText(response.body());
    }

    private String callGemini(String prompt) throws Exception {
        String guidedPrompt = JAPANESE_VIETNAMESE_TUTOR_PROMPT + "\nNoi dung nguoi hoc nhap:\n" + prompt;
        return callGeminiRaw(guidedPrompt);
    }

    private String callGeminiRaw(String prompt) throws Exception {
        String geminiKey = cleanEnv(this.geminiKey);
        if (geminiKey == null || geminiKey.isBlank()) {
            throw new IllegalStateException("GEMINI_API_KEY is not configured.");
        }
        String geminiUrl = cleanEnv(this.geminiUrl);

        String body = buildGeminiRequestBody(prompt);
        String lastError = null;

        for (String url : buildGeminiUrlCandidates(normalizeGeminiUrl(geminiUrl))) {
            log.info("Gemini: trying URL {}", url);

            HttpRequest.Builder requestBuilder = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body));

            if (geminiKey.startsWith("AIza")) {
                requestBuilder.header("x-goog-api-key", geminiKey);
            } else {
                requestBuilder.header("Authorization", "Bearer " + geminiKey);
            }

            HttpResponse<String> response = HttpClient.newHttpClient()
                    .send(requestBuilder.build(), HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 429 || response.statusCode() == 503) {
                lastError = "Gemini error (" + response.statusCode() + "): " + response.body();
                log.warn("Gemini: URL {} is temporarily unavailable, trying fallback. Response: {}", url, response.body());
                continue;
            }
            if (response.statusCode() >= 400) {
                log.warn("Gemini: URL {} returned status {}: {}", url, response.statusCode(), response.body());
                throw new IllegalStateException("Gemini error (" + response.statusCode() + "): " + response.body());
            }

            log.info("Gemini: URL {} succeeded", url);
            return extractGeminiText(response.body());
        }

        throw new IllegalStateException(lastError == null ? "Gemini request failed." : lastError);
    }

    private static String normalizeGeminiUrl(String url) {
        if (url == null || url.isBlank()) {
            return "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent";
        }

        if (url.startsWith("http://")) {
            url = url.replaceFirst("http://", "https://");
        }

        if (url.contains(":generateText") || url.contains(":generateMessage")) {
            url = url.replaceAll(":(generateText|generateMessage)$", ":generateContent");
        }
        if (url.contains("/v1beta2/")) {
            url = url.replaceFirst("/v1beta2/", "/v1beta/");
        }
        if (url.contains("/models/gemini-1.5-pro-preview:")) {
            url = url.replace("/models/gemini-1.5-pro-preview:", "/models/gemini-2.5-flash:");
        }
        if (url.contains("/models/text-bison-001:")) {
            url = url.replace("/models/text-bison-001:", "/models/gemini-2.5-flash:");
        }

        return url;
    }

    private static List<String> buildGeminiUrlCandidates(String primaryUrl) {
        List<String> urls = new ArrayList<>();
        urls.add(primaryUrl);
        if (primaryUrl.contains("/models/gemini-2.5-flash:")) {
            urls.add(primaryUrl.replace("/models/gemini-2.5-flash:", "/models/gemini-2.0-flash:"));
            urls.add(primaryUrl.replace("/models/gemini-2.5-flash:", "/models/gemini-2.0-flash-lite:"));
        }
        return urls.stream().distinct().toList();
    }

    private static String extractGeminiText(String responseBody) throws Exception {
        JsonNode root = objectMapper.readTree(responseBody);
        JsonNode textNode = root.path("candidates").path(0).path("content").path("parts").path(0).path("text");
        if (!textNode.isMissingNode() && !textNode.asText().isBlank()) {
            return textNode.asText();
        }
        return responseBody;
    }

    private static String extractOpenAIText(String responseBody) throws Exception {
        JsonNode root = objectMapper.readTree(responseBody);
        JsonNode textNode = root.path("choices").path(0).path("message").path("content");
        if (!textNode.isMissingNode() && !textNode.asText().isBlank()) {
            return textNode.asText();
        }
        return responseBody;
    }

    private static String buildGeminiRequestBody(String prompt) {
        return "{\"contents\":[{\"parts\":[{\"text\":\"" + jsonEscape(prompt) + "\"}]}]}";
    }

    private static List<ExtractedEntry> parseExtractedEntries(String response) throws Exception {
        String json = extractJsonArray(response);
        JsonNode root = objectMapper.readTree(json);
        List<ExtractedEntry> entries = new ArrayList<>();

        if (!root.isArray()) {
            return entries;
        }

        for (JsonNode node : root) {
            String term = node.path("term").asText("").trim();
            String entryResponse = node.path("response").asText("").trim();
            String realExampleVi = node.path("realExampleVi").asText("").trim();
            if (!term.isBlank() && !entryResponse.isBlank()) {
                entries.add(new ExtractedEntry(term, entryResponse, realExampleVi));
            }
        }
        return entries;
    }

    private static String extractJsonArray(String response) {
        String trimmed = response.trim();
        if (trimmed.startsWith("```")) {
            trimmed = trimmed.replaceFirst("^```(?:json)?\\s*", "").replaceFirst("\\s*```$", "").trim();
        }

        int start = trimmed.indexOf('[');
        int end = trimmed.lastIndexOf(']');
        if (start >= 0 && end > start) {
            return trimmed.substring(start, end + 1);
        }
        return trimmed;
    }

    private static String jsonEscape(String value) {
        return value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\r", "\\r")
                .replace("\n", "\\n")
                .replace("\t", "\\t");
    }

    private static String cleanEnv(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        if ((trimmed.startsWith("\"") && trimmed.endsWith("\"")) ||
                (trimmed.startsWith("'") && trimmed.endsWith("'"))) {
            trimmed = trimmed.substring(1, trimmed.length() - 1).trim();
        }
        return trimmed.isEmpty() ? null : trimmed;
    }
}
