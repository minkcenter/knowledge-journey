package com.knowledgejourney.catalog;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class CatalogApiIntegrationTest {

    private static final byte[] SAMPLE_PDF = "%PDF-1.4\n% test document\n".getBytes();
    private static final byte[] SAMPLE_PNG = new byte[]{
            (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x00, 0x00, 0x0D
    };

    @Autowired
    private MockMvc mockMvc;

    @Test
    @WithMockUser(roles = "ADMIN")
    void domainTopicGenreLifecycleAndValidationRules() throws Exception {
        long domainId = createDomain("Software Architecture", "Modular system design");
        long otherDomainId = createDomain("Economics", "Markets and cash flow");

        // Duplicate domain name -> 409 Conflict
        mockMvc.perform(post("/api/domains")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"software architecture","description":"Duplicate"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false));

        // Blank domain name -> 400 Bad Request
        mockMvc.perform(post("/api/domains")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"   "}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("name"));

        // Paginated list with keyword + activeOnly filter
        mockMvc.perform(get("/api/domains")
                        .param("keyword", "arch")
                        .param("activeOnly", "true")
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items", hasSize(1)))
                .andExpect(jsonPath("$.data.items[0].slug").value("software-architecture"));

        // Topic hierarchy
        long parentTopicId = createTopic(domainId, null, "Backend Design");
        long childTopicId = createTopic(domainId, parentTopicId, "REST Contracts");

        // Cross-domain parent rejected -> 400
        mockMvc.perform(post("/api/topics")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"domainId":%d,"parentId":%d,"name":"Invalid Child"}
                                """.formatted(otherDomainId, parentTopicId)))
                .andExpect(status().isBadRequest());

        // Cycle rejected -> 400
        mockMvc.perform(put("/api/topics/{id}", parentTopicId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"domainId":%d,"parentId":%d,"name":"Backend Design"}
                                """.formatted(domainId, childTopicId)))
                .andExpect(status().isBadRequest());

        // Cannot delete domain while topics exist -> 409
        mockMvc.perform(delete("/api/domains/{id}", domainId))
                .andExpect(status().isConflict());

        // Cannot delete parent topic while child exists -> 409
        mockMvc.perform(delete("/api/topics/{id}", parentTopicId))
                .andExpect(status().isConflict());

        // Genre lifecycle
        long genreId = createGenre("Reference Guide");
        mockMvc.perform(post("/api/genres")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Reference Guide"}
                                """))
                .andExpect(status().isConflict());

        mockMvc.perform(delete("/api/genres/{id}", genreId))
                .andExpect(status().isNoContent());

        // Clean up topics then domain succeeds
        mockMvc.perform(delete("/api/topics/{id}", childTopicId)).andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/topics/{id}", parentTopicId)).andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/domains/{id}", domainId)).andExpect(status().isNoContent());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void resourceBookChaptersSearchAndKindTransition() throws Exception {
        long domainId = createDomain("Databases", "Storage and querying");
        long topicId = createTopic(domainId, null, "SQL Modeling");
        long genreId = createGenre("Workbook");

        MvcResult createResult = mockMvc.perform(post("/api/resources")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "domainId": %d,
                                  "resourceKind": "BOOK",
                                  "title": "Schema Design Handbook",
                                  "author": "Knowledge Journey Team",
                                  "difficulty": "INTERMEDIATE",
                                  "estimatedMinutes": 240,
                                  "topicIds": [%d],
                                  "genreIds": [%d],
                                  "book": {
                                    "isbn": "978-0-111111-11-1",
                                    "publisher": "KJ Press",
                                    "publishYear": 2026,
                                    "pageCount": 180,
                                    "edition": "1st"
                                  }
                                }
                                """.formatted(domainId, topicId, genreId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.slug").value("schema-design-handbook"))
                .andExpect(jsonPath("$.data.book.isbn").value("978-0-111111-11-1"))
                .andExpect(jsonPath("$.data.topics", hasSize(1)))
                .andExpect(jsonPath("$.data.genres", hasSize(1)))
                .andReturn();

        long resourceId = extractId(createResult);

        // Search by keyword + topic + genre + kind + difficulty
        mockMvc.perform(get("/api/resources")
                        .param("keyword", "handbook")
                        .param("domainId", String.valueOf(domainId))
                        .param("topicId", String.valueOf(topicId))
                        .param("genreId", String.valueOf(genreId))
                        .param("resourceKind", "BOOK")
                        .param("difficulty", "INTERMEDIATE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items", hasSize(1)))
                .andExpect(jsonPath("$.data.items[0].pageCount").value(180));

        // Add chapter
        MvcResult chapterRes = mockMvc.perform(post("/api/resources/{id}/chapters", resourceId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"chapterNumber":1,"title":"Tables and Keys","startPage":1,"endPage":25}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.chapterNumber").value(1))
                .andReturn();
        long chapterId = extractId(chapterRes);

        // Duplicate chapter number -> 409
        mockMvc.perform(post("/api/resources/{id}/chapters", resourceId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"chapterNumber":1,"title":"Duplicate Chapter"}
                                """))
                .andExpect(status().isConflict());

        // Invalid page range -> 400
        mockMvc.perform(put("/api/resources/{id}/chapters/{chapterId}", resourceId, chapterId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"chapterNumber":1,"title":"Tables and Keys","startPage":30,"endPage":10}
                                """))
                .andExpect(status().isBadRequest());

        // Cannot delete topic/genre while attached to resource -> 409
        mockMvc.perform(delete("/api/topics/{id}", topicId)).andExpect(status().isConflict());
        mockMvc.perform(delete("/api/genres/{id}", genreId)).andExpect(status().isConflict());

        // Switching BOOK -> ARTICLE removes book metadata and chapters safely
        mockMvc.perform(put("/api/resources/{id}", resourceId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "domainId": %d,
                                  "resourceKind": "ARTICLE",
                                  "title": "Schema Design Handbook",
                                  "difficulty": "INTERMEDIATE",
                                  "publishStatus": "PUBLISHED",
                                  "topicIds": [%d],
                                  "genreIds": [%d]
                                }
                                """.formatted(domainId, topicId, genreId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.resourceKind").value("ARTICLE"))
                .andExpect(jsonPath("$.data.book").doesNotExist())
                .andExpect(jsonPath("$.data.chapters", hasSize(0)));

        // Delete resource succeeds
        mockMvc.perform(delete("/api/resources/{id}", resourceId))
                .andExpect(status().isNoContent());

        // Missing resource returns 404
        mockMvc.perform(get("/api/resources/{id}", resourceId))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void resourceFileUploadCompatibilityDownloadAndDelete() throws Exception {
        long domainId = createDomain("Design", "Visual basics");
        MvcResult firstRes = mockMvc.perform(post("/api/resources")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"domainId":%d,"resourceKind":"PDF","title":"Grid System Notes"}
                                """.formatted(domainId)))
                .andExpect(status().isCreated())
                .andReturn();
        long resourceId = extractId(firstRes);

        MvcResult secondRes = mockMvc.perform(post("/api/resources")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"domainId":%d,"resourceKind":"ARTICLE","title":"Color Contrast Notes"}
                                """.formatted(domainId)))
                .andExpect(status().isCreated())
                .andReturn();
        long otherResourceId = extractId(secondRes);

        // Incompatible kind/extension rejected -> 400
        MockMultipartFile pngAsPdf = new MockMultipartFile("file", "cover.png", "image/png", SAMPLE_PNG);
        mockMvc.perform(multipart("/api/resources/{id}/files", resourceId)
                        .file(pngAsPdf)
                        .param("kind", "PDF"))
                .andExpect(status().isBadRequest());

        // Valid PDF upload -> 201
        MockMultipartFile pdfFile = new MockMultipartFile("file", "grid-notes.pdf", "application/pdf", SAMPLE_PDF);
        MvcResult uploadResult = mockMvc.perform(multipart("/api/resources/{id}/files", resourceId)
                        .file(pdfFile)
                        .param("kind", "PDF"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.mimeType").value("application/pdf"))
                .andExpect(jsonPath("$.data.attachmentKind").value("PDF"))
                .andReturn();
        long fileId = extractId(uploadResult);

        // Download streams exact bytes with attachment disposition
        mockMvc.perform(get("/api/resources/{id}/files/{fileId}/download", resourceId, fileId))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/pdf"))
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("attachment")))
                .andExpect(content().bytes(SAMPLE_PDF));

        // Cross-resource download rejected -> 404
        mockMvc.perform(get("/api/resources/{id}/files/{fileId}/download", otherResourceId, fileId))
                .andExpect(status().isNotFound());

        // Delete file -> 204
        mockMvc.perform(delete("/api/resources/{id}/files/{fileId}", resourceId, fileId))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/resources/{id}/files", resourceId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(0)));
    }

    @Test
    void unknownMappedCatalogSubpathReturns404() throws Exception {
        mockMvc.perform(get("/api/resources/nonexistent/extra"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false));
    }

    private long createDomain(String name, String description) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/domains")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"%s","description":"%s"}
                                """.formatted(name, description)))
                .andExpect(status().isCreated())
                .andReturn();
        return extractId(result);
    }

    private long createTopic(long domainId, Long parentId, String name) throws Exception {
        String parentField = parentId == null ? "null" : String.valueOf(parentId);
        MvcResult result = mockMvc.perform(post("/api/topics")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"domainId":%d,"parentId":%s,"name":"%s"}
                                """.formatted(domainId, parentField, name)))
                .andExpect(status().isCreated())
                .andReturn();
        return extractId(result);
    }

    private long createGenre(String name) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/genres")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"%s"}
                                """.formatted(name)))
                .andExpect(status().isCreated())
                .andReturn();
        return extractId(result);
    }

    private long extractId(MvcResult result) throws Exception {
        Number id = JsonPath.read(result.getResponse().getContentAsString(), "$.data.id");
        return id.longValue();
    }
}
