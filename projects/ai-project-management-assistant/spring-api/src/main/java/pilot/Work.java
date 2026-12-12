package pilot;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.security.Principal;
import java.time.LocalDate;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@RestController
@RequestMapping("/api")
class Work {
    final JdbcTemplate db;
    Work(JdbcTemplate db) { this.db = db; }

    record Item(long id, String title, String description, String status, String priority,
                int storyPoints, String assignee, LocalDate dueDate) {}
    record Draft(@NotBlank @Size(max=150) String title, @NotNull @Size(max=1500) String description,
                 @NotNull @Pattern(regexp="Critical|High|Medium|Low") String priority,
                 @Min(1) @Max(13) int storyPoints, @NotNull @Size(max=80) String assignee) {}
    record Move(@NotNull @Pattern(regexp="Backlog|Ready|InProgress|Review|Done") String status) {}

    @GetMapping("/projects")
    Object projects() {
        return List.of(Map.of("id",1,"name","Eastlake Commons","description","Office fit-out","goal","Level 3 handoff"));
    }

    @GetMapping("/sprints/project/1")
    Object sprint() {
        var monday = LocalDate.now().with(java.time.DayOfWeek.MONDAY);
        return List.of(Map.of("id",1,"projectId",1,"name","Sprint 18","goal","Interior close-in",
            "startDate",monday,"endDate",monday.plusDays(11),"isActive",true));
    }

    @GetMapping("/work-items/project/1")
    List<Item> items() {
        return db.query("SELECT * FROM pilot_work ORDER BY id DESC", (r,i) ->
            new Item(r.getLong("id"),r.getString("title"),r.getString("description"),r.getString("status"),
                r.getString("priority"),r.getInt("points"),r.getString("owner_name"),r.getObject("due_date",LocalDate.class)));
    }

    @GetMapping("/events")
    Object events() {
        return db.query("SELECT e.*,w.title FROM pilot_events e JOIN pilot_work w ON w.id=e.item ORDER BY e.id DESC LIMIT 6",
            (r,i) -> Map.of("id",r.getLong("id"),"title",r.getString("title"),"actor",r.getString("actor"),
                "action",r.getString("action"),"time",r.getTimestamp("logged").toInstant()));
    }

    private Item log(long id, Principal user, String action) {
        db.update("INSERT INTO pilot_events(item,actor,action) VALUES (?,?,?)",id,user.getName(),action);
        return items().stream().filter(i -> i.id()==id).findFirst().orElseThrow();
    }

    @Transactional
    @PostMapping("/work-items")
    public Item add(@Valid @RequestBody Draft d, Principal user) {
        var key = new GeneratedKeyHolder();
        db.update(c -> {
            var stmt = c.prepareStatement("INSERT INTO pilot_work(title,description,status,priority,points,owner_name) VALUES (?,?,'Backlog',?,?,?)",new String[]{"id"});
            stmt.setString(1,d.title().trim());
            stmt.setString(2,d.description());
            stmt.setString(3,d.priority());
            stmt.setInt(4,d.storyPoints());
            stmt.setString(5,d.assignee());
            return stmt;
        },key);
        return log(key.getKey().longValue(),user,"added to backlog");
    }

    @Transactional
    @PatchMapping("/work-items/{id}/status")
    public Item move(@PathVariable long id,@Valid @RequestBody Move m,Principal user) {
        if (db.update("UPDATE pilot_work SET status=? WHERE id=?",m.status(),id)==0)
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        return log(id,user,"moved to "+m.status().replace("InProgress","In progress"));
    }
}
