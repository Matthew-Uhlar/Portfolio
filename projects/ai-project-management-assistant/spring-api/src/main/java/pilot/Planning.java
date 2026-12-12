package pilot;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.*;
import java.time.Duration;
import java.net.URI;
import java.net.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@RestController
@RequestMapping("/api/ai")
class Planning {
    private final Work work;
    private final ObjectMapper json;
    private final String key = System.getenv("ANTHROPIC_API_KEY");
    Planning(Work work,ObjectMapper json) { this.work=work; this.json=json; }

    record Story(String title,String description,String acceptanceCriteria,String priority,int suggestedPoints) {}
    record Plan(String overview,List<Story> stories) {}

    @GetMapping("/status")
    Object provider() {
        return Map.of("provider",key==null || key.isBlank() ? "Local planning rules" : "Claude drafts with local fallback · rule-based reports");
    }

    @PostMapping("/generate-stories")
    Plan stories(@RequestBody Map<String,Object> request) {
        String idea = Objects.toString(request.get("featureIdea"),"").strip();
        if (idea.isEmpty() || idea.length()>500) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        var local = new Plan("Local draft for field coordination", List.of(
            new Story("Field request",idea,"Record a location, responsible trade and target date before submission.","High",5),
            new Story("Supervisor sign-off","Review the field request and notify the owner.",
                "Save the reviewer and decision. Require a reason when returning work.","Medium",3)));
        if (key==null || key.isBlank()) return local;
        try {
            var payload = Map.of("model",System.getenv().getOrDefault("ANTHROPIC_MODEL","claude-haiku-4-5"),
                "max_tokens",900,"messages", List.of(Map.of("role","user","content",
                "Return JSON only. Draft construction stories for the idea in the first description. Follow this shape: "+json.writeValueAsString(local))));
            var call = HttpRequest.newBuilder(URI.create("https://api.anthropic.com/v1/messages"))
                .timeout(Duration.ofSeconds(12)).header("x-api-key",key).header("anthropic-version","2023-06-01")
                .header("Content-Type","application/json").POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(payload))).build();
            var response = HttpClient.newHttpClient().send(call,HttpResponse.BodyHandlers.ofString());
            if (response.statusCode()!=200) return local;
            var plan = json.readValue(json.readTree(response.body()).at("/content/0/text").asText(),Plan.class);
            if (!plan.stories().isEmpty() && plan.stories().stream().allMatch(s ->
                s.title()!=null && s.description()!=null && s.acceptanceCriteria()!=null &&
                Set.of("Low","Medium","High","Critical").contains(s.priority()) &&
                Set.of(1,2,3,5,8,13).contains(s.suggestedPoints()))) return new Plan("Claude draft",plan.stories());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception unavailable) {
            return local;
        }
        return local;
    }

    @PostMapping("/risk-review")
    Object risk() {
        var risks = work.items().stream().filter(i -> !"Done".equals(i.status()) &&
            ("Critical".equals(i.priority()) || i.storyPoints()>=8 || i.assignee().isBlank()))
            .map(i -> i.title()+" / "+(i.assignee().isBlank()?"Needs an owner":i.assignee()+" / "+i.storyPoints()+" pts")).toList();
        return Map.of("overallRisk",risks.isEmpty()?"Low":"High","risks",risks,"recommendations",
            risks.isEmpty()?List.of():List.of("Assign open requests and review critical work at the next site meeting."));
    }

    @PostMapping("/sprint-summary")
    Object summary() {
        var active = work.items().stream().filter(i -> !"Backlog".equals(i.status())).toList();
        var done = active.stream().filter(i -> "Done".equals(i.status())).map(Work.Item::title).toList();
        return Map.of("summary",done.size()+" of "+active.size()+" items complete.","highlights",done,
            "nextSteps",active.stream().filter(i -> "Review".equals(i.status())).map(i -> i.assignee()+" / "+i.title()).toList());
    }
}
