package com.openkm.dao;

import com.openkm.core.PathNotFoundException;
import com.openkm.dao.bean.NodeBase;
import com.openkm.dao.bean.NodeDocument;
import com.openkm.dao.bean.NodeDocumentVersion;
import com.openkm.dao.bean.NodeFolder;
import com.openkm.module.db.stuff.FsDataStore;
import com.openkm.module.db.stuff.LockHelper;
import com.openkm.module.db.stuff.SecurityHelper;
import com.openkm.vernum.VersionNumerationAdapter;
import com.openkm.vernum.VersionNumerationFactory;
import org.hibernate.Query;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.hibernate.classic.Session;
import org.junit.Test;
import org.mockito.MockedStatic;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Calendar;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

public class NodeDocumentDAOCOE891Test {

    @SuppressWarnings({ "rawtypes", "unchecked" })
    private NodeDocument mockDocumentWithCollections() {
        NodeDocument doc = mock(NodeDocument.class);
        when(doc.getKeywords()).thenReturn(new HashSet());
        when(doc.getCategories()).thenReturn(new HashSet());
        when(doc.getSubscriptors()).thenReturn(new HashSet());
        when(doc.getUserPermissions()).thenReturn(new HashMap());
        when(doc.getRolePermissions()).thenReturn(new HashMap());
        when(doc.getProperties()).thenReturn(new HashSet());
        return doc;
    }

    @Test
    public void findByPk_shouldReturnDocumentWhenFound() throws Exception {
        SessionFactory sessionFactory = mock(SessionFactory.class);
        Session session = mock(Session.class);
        Query query = mock(Query.class);
        NodeDocument found = mockDocumentWithCollections();

        try (MockedStatic<HibernateUtil> hibernateUtil = mockStatic(HibernateUtil.class);
             MockedStatic<SecurityHelper> securityHelper = mockStatic(SecurityHelper.class)) {

            hibernateUtil.when(HibernateUtil::getSessionFactory).thenReturn(sessionFactory);
            when(sessionFactory.openSession()).thenReturn(session);
            when(session.createQuery(anyString())).thenReturn(query);
            when(query.setString(eq("uuid"), eq("uuid-1"))).thenReturn(query);
            when(query.setMaxResults(1)).thenReturn(query);
            when(query.uniqueResult()).thenReturn(found);

            NodeDocument result = NodeDocumentDAO.getInstance().findByPk("uuid-1");

            assertSame(found, result);
            verify(query).setString("uuid", "uuid-1");
        }
    }

    @Test(expected = PathNotFoundException.class)
    public void findByPk_shouldThrowWhenNotFound() throws Exception {
        SessionFactory sessionFactory = mock(SessionFactory.class);
        Session session = mock(Session.class);
        Query query = mock(Query.class);

        try (MockedStatic<HibernateUtil> hibernateUtil = mockStatic(HibernateUtil.class);
             MockedStatic<SecurityHelper> securityHelper = mockStatic(SecurityHelper.class)) {

            hibernateUtil.when(HibernateUtil::getSessionFactory).thenReturn(sessionFactory);
            when(sessionFactory.openSession()).thenReturn(session);
            when(session.createQuery(anyString())).thenReturn(query);
            when(query.setString(eq("uuid"), eq("missing"))).thenReturn(query);
            when(query.setMaxResults(1)).thenReturn(query);
            when(query.uniqueResult()).thenReturn(null);

            NodeDocumentDAO.getInstance().findByPk("missing");
        }
    }

    @Test
    public void findAll_shouldReturnList() throws Exception {
        SessionFactory sessionFactory = mock(SessionFactory.class);
        Session session = mock(Session.class);
        Query query = mock(Query.class);
        NodeDocument d1 = mockDocumentWithCollections();
        NodeDocument d2 = mockDocumentWithCollections();
        List<NodeDocument> docs = Arrays.asList(d1, d2);

        try (MockedStatic<HibernateUtil> hibernateUtil = mockStatic(HibernateUtil.class);
             MockedStatic<SecurityHelper> securityHelper = mockStatic(SecurityHelper.class)) {

            hibernateUtil.when(HibernateUtil::getSessionFactory).thenReturn(sessionFactory);
            when(sessionFactory.openSession()).thenReturn(session);
            when(session.createQuery(anyString())).thenReturn(query);
            when(query.list()).thenReturn(docs);

            List<NodeDocument> result = NodeDocumentDAO.getInstance().findAll();

            assertEquals(2, result.size());
        }
    }

    @Test
    public void create_shouldPersistDocumentAndFirstVersion() throws Exception {
        SessionFactory sessionFactory = mock(SessionFactory.class);
        Session session = mock(Session.class);
        Transaction tx = mock(Transaction.class);
        NodeBase parent = mock(NodeBase.class);
        NodeBaseDAO nodeBaseDAO = mock(NodeBaseDAO.class);
        VersionNumerationAdapter adapter = mock(VersionNumerationAdapter.class);

        NodeDocument nDoc = new NodeDocument();
        nDoc.setUuid("doc-1");
        nDoc.setParent("parent-1");
        nDoc.setName("a.pdf");
        nDoc.setAuthor("user");
        nDoc.setCreated(Calendar.getInstance());
        nDoc.setMimeType("application/pdf");

        ByteArrayInputStream is = new ByteArrayInputStream("abc".getBytes(StandardCharsets.UTF_8));

        try (MockedStatic<HibernateUtil> hibernateUtil = mockStatic(HibernateUtil.class);
             MockedStatic<SecurityHelper> securityHelper = mockStatic(SecurityHelper.class);
             MockedStatic<NodeBaseDAO> nodeBaseDAOStatic = mockStatic(NodeBaseDAO.class);
             MockedStatic<VersionNumerationFactory> verFactory = mockStatic(VersionNumerationFactory.class);
             MockedStatic<FsDataStore> fsDataStore = mockStatic(FsDataStore.class)) {

            hibernateUtil.when(HibernateUtil::getSessionFactory).thenReturn(sessionFactory);
            when(sessionFactory.openSession()).thenReturn(session);
            when(session.beginTransaction()).thenReturn(tx);
            when(session.load(NodeBase.class, "parent-1")).thenReturn(parent);

            nodeBaseDAOStatic.when(NodeBaseDAO::getInstance).thenReturn(nodeBaseDAO);
            verFactory.when(VersionNumerationFactory::getVersionNumerationAdapter).thenReturn(adapter);
            when(adapter.getInitialVersionNumber()).thenReturn("1.0");

            NodeDocumentVersion result = NodeDocumentDAO.getInstance().create(nDoc, is, 3L);

            assertNotNull(result);
            assertEquals("doc-1", result.getParent());
            assertEquals("1.0", result.getName());
            assertTrue(result.isCurrent());
            assertEquals(3L, result.getSize());
            verify(session).save(nDoc);
            verify(session).save(any(NodeDocumentVersion.class));
        }
    }

    @Test
    public void delete_shouldMoveDocumentToTrash() throws Exception {
        SessionFactory sessionFactory = mock(SessionFactory.class);
        Session session = mock(Session.class);
        Transaction tx = mock(Transaction.class);
        NodeBaseDAO nodeBaseDAO = mock(NodeBaseDAO.class);

        NodeFolder trash = new NodeFolder();
        trash.setContext("trashCtx");
        trash.setPath("/trash");

        NodeDocument doc = new NodeDocument();
        doc.setUuid("doc-1");
        doc.setContext("oldCtx");
        doc.setParent("oldParent");
        doc.setName("report.pdf");

        try (MockedStatic<HibernateUtil> hibernateUtil = mockStatic(HibernateUtil.class);
             MockedStatic<SecurityHelper> securityHelper = mockStatic(SecurityHelper.class);
             MockedStatic<LockHelper> lockHelper = mockStatic(LockHelper.class);
             MockedStatic<NodeBaseDAO> nodeBaseDAOStatic = mockStatic(NodeBaseDAO.class)) {

            hibernateUtil.when(HibernateUtil::getSessionFactory).thenReturn(sessionFactory);
            when(sessionFactory.openSession()).thenReturn(session);
            when(session.beginTransaction()).thenReturn(tx);
            when(session.load(NodeFolder.class, "trash-1")).thenReturn(trash);
            when(session.load(NodeDocument.class, "doc-1")).thenReturn(doc);

            nodeBaseDAOStatic.when(NodeBaseDAO::getInstance).thenReturn(nodeBaseDAO);
            when(nodeBaseDAO.testItemExistence(session, "trash-1", "report.pdf")).thenReturn(false);

            NodeDocumentDAO.getInstance().delete("report.pdf", "doc-1", "trash-1");

            assertEquals("trash-1", doc.getParent());
            assertEquals("trashCtx", doc.getContext());
            assertEquals("report.pdf", doc.getName());
            assertEquals("/trash/report.pdf", doc.getPath());
            verify(session).update(doc);
        }
    }
}