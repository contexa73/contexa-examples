package io.contexa.contexaexampledocuments.agent;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

import java.util.List;

/** The drawing revisions of a project, without any decision. */
@Service
public class DrawingHistory {

    private final JdbcClient jdbc;

    DrawingHistory(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<DrawingRevision> latest(String projectKey, int items) {
        return jdbc.sql("""
                        select no, project_key, drawing, revision, revised_on, change_note as change
                          from drawing_revision where project_key = ? order by revised_on desc, no desc limit ?""")
                .params(projectKey, items).query(DrawingRevision.class).list();
    }

    public int stored(String projectKey) {
        return jdbc.sql("select count(*) from drawing_revision where project_key = ?").param(projectKey)
                .query(Integer.class).single();
    }
}
