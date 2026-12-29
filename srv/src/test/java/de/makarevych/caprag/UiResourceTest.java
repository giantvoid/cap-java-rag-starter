package de.makarevych.caprag;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class UiResourceTest {

  @Autowired private MockMvc mockMvc;

  @Test
  void localUiPagesAreServed() throws Exception {
    mockMvc.perform(get("/index.html")).andExpect(status().isOk());
    mockMvc.perform(get("/admin/index.html")).andExpect(status().isOk());
    mockMvc.perform(get("/chat/index.html")).andExpect(status().isOk());
    mockMvc.perform(get("/admin/resources/sap-ui-core.js")).andExpect(status().isOk());
    mockMvc.perform(get("/chat/resources/sap-ui-core.js")).andExpect(status().isOk());
    mockMvc.perform(get("/admin/resources/sap-ui-version.json")).andExpect(status().isOk());
    mockMvc.perform(get("/chat/resources/sap-ui-version.json")).andExpect(status().isOk());
    mockMvc.perform(get("/api/admin/Documents")).andExpect(status().isUnauthorized());
  }

  @Test
  void builtUiDoesNotLoadExternalResources() throws Exception {
    Path staticRoot = Path.of("src/main/resources/static");
    if (!Files.isDirectory(staticRoot)) {
      staticRoot = Path.of("srv/src/main/resources/static");
    }
    assertTrue(Files.isDirectory(staticRoot), "UI build output is missing");
    String admin = Files.readString(staticRoot.resolve("admin/index.html"));
    String chat = Files.readString(staticRoot.resolve("chat/index.html"));
    assertTrue(admin.contains("resources/sap-ui-core.js"));
    assertTrue(chat.contains("resources/sap-ui-core.js"));
    assertFalse(admin.contains("https://"));
    assertFalse(chat.contains("https://"));
    assertFalse(admin.contains("ui5.sap.com"));
    assertFalse(chat.contains("ui5.sap.com"));
    assertTrue(Files.isRegularFile(staticRoot.resolve("admin/resources/sap-ui-core.js")));
    assertTrue(Files.isRegularFile(staticRoot.resolve("chat/resources/sap-ui-core.js")));
    assertTrue(Files.isRegularFile(staticRoot.resolve("admin/resources/sap-ui-version.json")));
    assertTrue(Files.isRegularFile(staticRoot.resolve("chat/resources/sap-ui-version.json")));
    assertTrue(
        Files.isRegularFile(
            staticRoot.resolve("admin/resources/sap/m/themes/sap_horizon/library.css")));
    assertTrue(
        Files.isRegularFile(
            staticRoot.resolve("chat/resources/sap/m/themes/sap_horizon/library.css")));
    assertTrue(
        Files.isRegularFile(staticRoot.resolve("admin/resources/sap/fe/base/library.js")));
    assertTrue(
        Files.isRegularFile(staticRoot.resolve("admin/resources/sap/fe/controls/library.js")));
  }
}
