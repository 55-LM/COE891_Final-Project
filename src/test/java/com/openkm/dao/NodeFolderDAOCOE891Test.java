package com.openkm.dao;

import com.openkm.core.Config;
import com.openkm.core.ItemExistsException;
import com.openkm.dao.bean.NodeBase;
import com.openkm.dao.bean.NodeFolder;
import com.openkm.module.db.stuff.SecurityHelper;
import org.hibernate.Query;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.hibernate.classic.Session;
import org.junit.Test;
import org.mockito.MockedStatic;

import java.util.HashMap;
import java.util.HashSet;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

public class NodeFolderDAOCOE891Test {

    @SuppressWarnings({ "rawtypes", "unchecked" })
    private NodeFolder mockFolderWithCollections() {
        NodeFolder folder = mock(NodeFolder.class);
        when(folder.getKeywords()).thenReturn(new HashSet());
        when(folder.getCategories()).thenReturn(new HashSet());
        when(folder.getSubscriptors()).thenReturn(new HashSet());
        when(folder.getUserPermissions()).thenReturn(new HashMap());
        when(folder.getRolePermissions()).thenReturn(new HashMap());
        when(folder.getProperties()).thenReturn(new HashSet());
        return folder;
    }

    @Test
    public void create_shouldPersistFolder() throws Exception {
        SessionFactory sessionFactory = mock(SessionFactory.class);
        Session session = mock(Session.class);
        Transaction tx = mock(Transaction.class);
        NodeBase parent = mock(NodeBase.class);
        NodeBaseDAO nodeBaseDAO = mock(NodeBaseDAO.class);

        NodeFolder folder = new NodeFolder();
        folder.setParent("parent-1");
        folder.setName("child");

        try (MockedStatic<HibernateUtil> hibernateUtil = mockStatic(HibernateUtil.class);
             MockedStatic<SecurityHelper> securityHelper = mockStatic(SecurityHelper.class);
             MockedStatic<NodeBaseDAO> nodeBaseDAOStatic = mockStatic(NodeBaseDAO.class)) {

            hibernateUtil.when(HibernateUtil::getSessionFactory).thenReturn(sessionFactory);
            when(sessionFactory.openSession()).thenReturn(session);
            when(session.beginTransaction()).thenReturn(tx);
            when(session.load(NodeBase.class, "parent-1")).thenReturn(parent);

            nodeBaseDAOStatic.when(NodeBaseDAO::getInstance).thenReturn(nodeBaseDAO);

            NodeFolderDAO.getInstance().create(folder);

            verify(session).save(folder);
        }
    }

    @Test
    public void move_shouldUpdateFolderWhenDestinationIsDifferent() throws Exception {
        SessionFactory sessionFactory = mock(SessionFactory.class);
        Session session = mock(Session.class);
        Transaction tx = mock(Transaction.class);
        NodeBaseDAO nodeBaseDAO = mock(NodeBaseDAO.class);

        NodeFolder destination = new NodeFolder();
        destination.setContext("ctx");
        destination.setPath("/dst");

        NodeFolder folder = new NodeFolder();
        folder.setUuid("fld-1");
        folder.setContext("ctx");
        folder.setName("docs");
        folder.setParent("old-parent");

        try (MockedStatic<HibernateUtil> hibernateUtil = mockStatic(HibernateUtil.class);
             MockedStatic<SecurityHelper> securityHelper = mockStatic(SecurityHelper.class);
             MockedStatic<NodeBaseDAO> nodeBaseDAOStatic = mockStatic(NodeBaseDAO.class)) {

            hibernateUtil.when(HibernateUtil::getSessionFactory).thenReturn(sessionFactory);
            when(sessionFactory.openSession()).thenReturn(session);
            when(session.beginTransaction()).thenReturn(tx);
            when(session.load(NodeFolder.class, "dst-1")).thenReturn(destination);
            when(session.load(NodeFolder.class, "fld-1")).thenReturn(folder);

            nodeBaseDAOStatic.when(NodeBaseDAO::getInstance).thenReturn(nodeBaseDAO);

            NodeFolderDAO.getInstance().move("fld-1", "dst-1");

            assertEquals("dst-1", folder.getParent());
            verify(session).update(folder);
        }
    }

    @Test(expected = ItemExistsException.class)
    public void move_shouldThrowWhenMovingToItself() throws Exception {
        SessionFactory sessionFactory = mock(SessionFactory.class);
        Session session = mock(Session.class);
        Transaction tx = mock(Transaction.class);
        NodeBaseDAO nodeBaseDAO = mock(NodeBaseDAO.class);

        NodeFolder folder = new NodeFolder();
        folder.setUuid("same");
        folder.setContext("ctx");
        folder.setName("docs");
        folder.setParent("old-parent");

        try (MockedStatic<HibernateUtil> hibernateUtil = mockStatic(HibernateUtil.class);
             MockedStatic<SecurityHelper> securityHelper = mockStatic(SecurityHelper.class);
             MockedStatic<NodeBaseDAO> nodeBaseDAOStatic = mockStatic(NodeBaseDAO.class)) {

            hibernateUtil.when(HibernateUtil::getSessionFactory).thenReturn(sessionFactory);
            when(sessionFactory.openSession()).thenReturn(session);
            when(session.beginTransaction()).thenReturn(tx);
            when(session.load(NodeFolder.class, "same")).thenReturn(folder);

            nodeBaseDAOStatic.when(NodeBaseDAO::getInstance).thenReturn(nodeBaseDAO);
            when(nodeBaseDAO.getPathFromUuid("same")).thenReturn("/same");

            NodeFolderDAO.getInstance().move("same", "same");
        }
    }

    @Test
    public void findByPk_shouldReturnSyntheticRootFolderForRootUuid() throws Exception {
        NodeFolder folder = NodeFolderDAO.getInstance().findByPk(Config.ROOT_NODE_UUID);

        assertNotNull(folder);
        assertEquals(Config.ROOT_NODE_UUID, folder.getUuid());
        assertEquals("", folder.getName());
    }

    @Test
    public void findByPk_shouldReturnFolderWhenFound() throws Exception {
        SessionFactory sessionFactory = mock(SessionFactory.class);
        Session session = mock(Session.class);
        Query query = mock(Query.class);
        NodeFolder folder = mockFolderWithCollections();

        try (MockedStatic<HibernateUtil> hibernateUtil = mockStatic(HibernateUtil.class);
             MockedStatic<SecurityHelper> securityHelper = mockStatic(SecurityHelper.class)) {

            hibernateUtil.when(HibernateUtil::getSessionFactory).thenReturn(sessionFactory);
            when(sessionFactory.openSession()).thenReturn(session);
            when(session.createQuery(anyString())).thenReturn(query);
            when(query.setString(eq("uuid"), eq("fld-1"))).thenReturn(query);
            when(query.setMaxResults(1)).thenReturn(query);
            when(query.uniqueResult()).thenReturn(folder);

            NodeFolder result = NodeFolderDAO.getInstance().findByPk("fld-1");

            assertSame(folder, result);
        }
    }
}