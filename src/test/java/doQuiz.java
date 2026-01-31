import com.microsoft.playwright.*;
import com.microsoft.playwright.options.SelectOption;
import page.GeminiService;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.nio.file.Paths;
import java.util.List;

public class doQuiz {
    public static void main(String[] args) {
        String questionsToRun = "50";
        int totalQuestions = Integer.parseInt(questionsToRun);

        try (Playwright playwright = Playwright.create();
             PrintWriter logFile = new PrintWriter(new FileWriter("quiz_results.txt", true))) {

            Browser browser = playwright.chromium().launch(new BrowserType.LaunchOptions()
                    .setHeadless(false)
                    .setSlowMo(200)); // SPEED UP: Reduced from 800ms to 200ms

            Page page = browser.newPage();
            GeminiService ai = new GeminiService();

            try {
                // 1. Login
                page.navigate("https://www.iwacusoft.com/index");
                page.locator("input[placeholder*='Phone']").fill("0786862261");
                page.locator("input[placeholder*='PIN']").fill("12345");
                page.click("//button[contains(., 'Log in')] | //div[@role='button'][contains(., 'Log in')]");

                // 2. Navigation
                page.waitForTimeout(1500); // SPEED UP: Reduced from 3000ms
                page.click("li[class='mk-premium'] div[class='text-container']");
                page.click(".btn.btn-success.btn-lg.rounded-pill.shadow.px-5");

                // 3. Quiz Setup
                page.selectOption("#subcategory-3", new SelectOption().setIndex(2));
                page.selectOption("#mySelect", new SelectOption().setValue(questionsToRun));
                page.click("//a[contains(@onclick, \"selectLevel('advanced')\")]");
                page.click("//button[contains(text(), 'START')]");
                page.waitForTimeout(3000); // SPEED UP: Reduced from 5000ms

                FrameLocator quizFrame = page.frameLocator("#iframeId");

                for (int i = 1; i <= totalQuestions; i++) {
                    quizFrame.locator("#qTitle").waitFor();

                    // SPEED UP: Reduced to 2.5s. This keeps you at ~24 requests per minute.
                    // If you get a 429 error, increase this back to 3000 or 4000.
                    page.waitForTimeout(2500);

                    while (quizFrame.locator("#qTitle").innerText().contains("Loading")) {
                        page.waitForTimeout(200);
                    }

                    String questionText = quizFrame.locator("#qTitle").innerText();
                    List<String> optionsList = quizFrame.locator(".opt .txt").allInnerTexts();
                    String optionsString = String.join(", ", optionsList);

                    System.out.println("--- Question " + i + " / " + totalQuestions + " ---");
                    String prompt = "Provide ONLY the exact text of the correct choice from these options: "
                            + optionsString + ". Question: " + questionText;

                    String bestAnswer = ai.askGemini(prompt);
                    System.out.println("AI Selection: [" + bestAnswer + "]");

                    logFile.println("Q" + i + ": " + questionText);
                    logFile.println("A" + i + ": " + bestAnswer);
                    logFile.println("------------------------------------------------");
                    logFile.flush();

                    if (!bestAnswer.equals("Error")) {
                        Locator targetOption = quizFrame.locator(".opt").filter(new Locator.FilterOptions().setHasText(bestAnswer)).first();

                        if (targetOption.isVisible()) {
                            targetOption.click();

                            // PROTECTION: Wait for Submit button
                            Locator submitBtn = quizFrame.locator("button:has-text('Submit'), .btn:has-text('Submit')").first();

                            // SPEED UP: Reduced from 1000ms to 300ms.
                            // This is just enough time for the button to enable.
                            page.waitForTimeout(300);

                            submitBtn.click(new Locator.ClickOptions().setForce(true));
                        }
                    } else {
                        System.err.println("Stopping due to AI Error.");
                        break;
                    }

                    // SPEED UP: Reduced from 1500ms to 800ms.
                    page.waitForTimeout(800);
                }

            } catch (Exception e) {
                page.screenshot(new Page.ScreenshotOptions().setPath(Paths.get("error_capture.png")));
                e.printStackTrace();
            }
            browser.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}