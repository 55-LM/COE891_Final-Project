package com.openkm.ws.endpoint;

import com.openkm.bean.Document;
import com.openkm.module.DocumentModule;
import com.openkm.module.ModuleManager;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

import javax.activation.DataHandler;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

public class DocumentServiceCOE891Test {

    @Test
    public void createSimple_shouldBuildDocumentAndDelegate() throws Exception {
        DocumentService service = new DocumentService();
        DocumentModule dm = mock(DocumentModule.class);
        DataHandler content = mock(DataHandler.class);
        ByteArrayInputStream stream =
                new ByteArrayInputStream("abc".getBytes(StandardCharsets.UTF_8));
        Document created = new Document();

        when(content.getInputStream()).thenReturn(stream);

        try (MockedStatic<ModuleManager> moduleManager = org.mockito.Mockito.mockStatic(ModuleManager.class)) {
            moduleManager.when(ModuleManager::getDocumentModule).thenReturn(dm);
            when(dm.create(eq("token"), any(Document.class), any(InputStream.class))).thenReturn(created);

            Document result = service.createSimple("token", "/okm:root/test.txt", content);

            assertSame(created, result);

            ArgumentCaptor<Document> captor = ArgumentCaptor.forClass(Document.class);
            verify(dm).create(eq("token"), captor.capture(), any(InputStream.class));
            assertEquals("/okm:root/test.txt", captor.getValue().getPath());
        }
    }

    @Test
    public void delete_shouldDelegateToDocumentModule() throws Exception {
        DocumentService service = new DocumentService();
        DocumentModule dm = mock(DocumentModule.class);

        try (MockedStatic<ModuleManager> moduleManager = org.mockito.Mockito.mockStatic(ModuleManager.class)) {
            moduleManager.when(ModuleManager::getDocumentModule).thenReturn(dm);

            service.delete("token", "/okm:root/file.txt");

            verify(dm).delete("token", "/okm:root/file.txt");
        }
    }

    @Test
    public void rename_shouldDelegateAndReturnDocument() throws Exception {
        DocumentService service = new DocumentService();
        DocumentModule dm = mock(DocumentModule.class);
        Document renamed = new Document();
        renamed.setPath("/okm:root/new.txt");

        try (MockedStatic<ModuleManager> moduleManager = org.mockito.Mockito.mockStatic(ModuleManager.class)) {
            moduleManager.when(ModuleManager::getDocumentModule).thenReturn(dm);
            when(dm.rename("token", "/okm:root/old.txt", "new.txt")).thenReturn(renamed);

            Document result = service.rename("token", "/okm:root/old.txt", "new.txt");

            assertSame(renamed, result);
            verify(dm).rename("token", "/okm:root/old.txt", "new.txt");
        }
    }

    @Test
    public void getContent_shouldWrapReturnedStreamInDataHandler() throws Exception {
        DocumentService service = new DocumentService();
        DocumentModule dm = mock(DocumentModule.class);
        byte[] bytes = "hello".getBytes(StandardCharsets.UTF_8);

        try (MockedStatic<ModuleManager> moduleManager = org.mockito.Mockito.mockStatic(ModuleManager.class)) {
            moduleManager.when(ModuleManager::getDocumentModule).thenReturn(dm);
            when(dm.getContent("token", "/okm:root/file.txt", true))
                    .thenReturn(new ByteArrayInputStream(bytes));

            DataHandler handler = service.getContent("token", "/okm:root/file.txt", true);

            assertNotNull(handler);
            assertEquals("application/octet-stream", handler.getContentType());

            byte[] roundTrip = new byte[5];
            assertEquals(5, handler.getInputStream().read(roundTrip));
            assertArrayEquals(bytes, roundTrip);
        }
    }
}