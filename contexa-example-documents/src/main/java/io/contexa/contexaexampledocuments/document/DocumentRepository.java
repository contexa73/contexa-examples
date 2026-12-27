package io.contexa.contexaexampledocuments.document;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

@Repository
public class DocumentRepository {

    private static final String SELECT = """
            select no, project_key, group_key, title_ko, title_en, document_type, department, sensitivity
              from document""";

    private final JdbcClient jdbc;

    DocumentRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<Document> all() {
        return jdbc.sql(SELECT + " order by project_key desc, group_key, no").query(Document.class).list();
    }

    public Optional<Document> find(int no) {
        return jdbc.sql(SELECT + " where no = :no").param("no", no).query(Document.class).optional();
    }

    public Document get(int no) {
        return find(no).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    public List<Document> of(String projectKey, String groupKey) {
        List<Document> documents = jdbc.sql(SELECT + " where project_key = :project and group_key = :group order by no")
                .param("project", projectKey).param("group", groupKey).query(Document.class).list();
        if (documents.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return documents;
    }
}
