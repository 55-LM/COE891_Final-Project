package com.openkm.dao;

import com.openkm.bean.nr.NodeResultSet;
import com.openkm.core.Config;
import com.openkm.dao.bean.NodeDocument;
import com.openkm.dao.bean.NodeFolder;
import com.openkm.dao.bean.NodeMail;
import org.apache.lucene.index.IndexReader;
import org.apache.lucene.search.MatchAllDocsQuery;
import org.apache.lucene.search.Query;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.hibernate.classic.Session;
import org.hibernate.search.FullTextQuery;
import org.hibernate.search.FullTextSession;
import org.hibernate.search.Search;
import org.hibernate.search.SearchFactory;
import org.hibernate.search.reader.ReaderProvider;
import org.hibernate.search.store.DirectoryProvider;
import org.junit.Test;
import org.mockito.MockedStatic;

import java.lang.reflect.Field;
import java.util.Collections;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class SearchDAOCOE891Test {

    @Test
    public void parseQuery_shouldReturnQueryForValidExpression() throws Exception {
        Query query = SearchDAO.getInstance().parseQuery("hello", NodeDocument.TEXT_FIELD);

        assertNotNull(query);
    }

    @Test(expected = com.openkm.core.ParseException.class)
    public void parseQuery_shouldThrowForInvalidExpression() throws Exception {
        SearchDAO.getInstance().parseQuery("title:(", NodeDocument.TEXT_FIELD);
    }

    @Test
    public void findByQuery_shouldReturnEmptyResultSetForLucenePath() throws Exception {
        setSecuritySearchEvaluation(SearchDAO.SEARCH_LUCENE);

        SessionFactory sessionFactory = mock(SessionFactory.class);
        Session session = mock(Session.class);
        FullTextSession ftSession = mock(FullTextSession.class);
        Transaction tx = mock(Transaction.class);
        FullTextQuery ftq = mock(FullTextQuery.class);

        try (MockedStatic<HibernateUtil> hibernateUtil = org.mockito.Mockito.mockStatic(HibernateUtil.class);
             MockedStatic<Search> searchStatic = org.mockito.Mockito.mockStatic(Search.class)) {

            hibernateUtil.when(HibernateUtil::getSessionFactory).thenReturn(sessionFactory);
            when(sessionFactory.openSession()).thenReturn(session);

            searchStatic.when(() -> Search.getFullTextSession(session)).thenReturn(ftSession);

            when(ftSession.beginTransaction()).thenReturn(tx);
            when(ftSession.createFullTextQuery(any(Query.class), eq(NodeDocument.class), eq(NodeFolder.class), eq(NodeMail.class)))
                    .thenReturn(ftq);
            when(ftq.iterate()).thenReturn(Collections.<Object[]>emptyList().iterator());
            when(ftq.getResultSize()).thenReturn(0);

            NodeResultSet result = SearchDAO.getInstance().findByQuery(new MatchAllDocsQuery(), 0, 10);

            assertNotNull(result);
            assertEquals(0, result.getTotal());
            assertNotNull(result.getResults());
            assertEquals(0, result.getResults().size());
        }
    }

    @Test
    public void findBySimpleQuery_shouldReturnEmptyResultSetForLucenePath() throws Exception {
        setSecuritySearchEvaluation(SearchDAO.SEARCH_LUCENE);

        SessionFactory sessionFactory = mock(SessionFactory.class);
        Session session = mock(Session.class);
        FullTextSession ftSession = mock(FullTextSession.class);
        Transaction tx = mock(Transaction.class);
        FullTextQuery ftq = mock(FullTextQuery.class);

        try (MockedStatic<HibernateUtil> hibernateUtil = org.mockito.Mockito.mockStatic(HibernateUtil.class);
             MockedStatic<Search> searchStatic = org.mockito.Mockito.mockStatic(Search.class)) {

            hibernateUtil.when(HibernateUtil::getSessionFactory).thenReturn(sessionFactory);
            when(sessionFactory.openSession()).thenReturn(session);

            searchStatic.when(() -> Search.getFullTextSession(session)).thenReturn(ftSession);

            when(ftSession.beginTransaction()).thenReturn(tx);
            when(ftSession.createFullTextQuery(any(Query.class), eq(NodeDocument.class), eq(NodeFolder.class), eq(NodeMail.class)))
                    .thenReturn(ftq);
            when(ftq.iterate()).thenReturn(Collections.<Object[]>emptyList().iterator());
            when(ftq.getResultSize()).thenReturn(0);

            NodeResultSet result = SearchDAO.getInstance().findBySimpleQuery("hello", 0, 10);

            assertNotNull(result);
            assertEquals(0, result.getTotal());
            assertNotNull(result.getResults());
            assertEquals(0, result.getResults().size());
        }
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    @Test
    public void moreLikeThis_shouldReturnEmptySetWhenNoExtractedText() throws Exception {
        SessionFactory sessionFactory = mock(SessionFactory.class);
        Session session = mock(Session.class);
        FullTextSession ftSession = mock(FullTextSession.class);
        Transaction tx = mock(Transaction.class);
        SearchFactory searchFactory = mock(SearchFactory.class);
        DirectoryProvider provider = mock(DirectoryProvider.class);
        ReaderProvider readerProvider = mock(ReaderProvider.class);
        IndexReader reader = mock(IndexReader.class);
        NodeDocumentDAO nodeDocumentDAO = mock(NodeDocumentDAO.class);

        try (MockedStatic<HibernateUtil> hibernateUtil = org.mockito.Mockito.mockStatic(HibernateUtil.class);
             MockedStatic<Search> searchStatic = org.mockito.Mockito.mockStatic(Search.class);
             MockedStatic<NodeDocumentDAO> nodeDocumentDAOStatic = org.mockito.Mockito.mockStatic(NodeDocumentDAO.class)) {

            hibernateUtil.when(HibernateUtil::getSessionFactory).thenReturn(sessionFactory);
            when(sessionFactory.openSession()).thenReturn(session);

            searchStatic.when(() -> Search.getFullTextSession(session)).thenReturn(ftSession);

            when(ftSession.beginTransaction()).thenReturn(tx);
            when(ftSession.getSearchFactory()).thenReturn(searchFactory);
            when(searchFactory.getDirectoryProviders(NodeDocument.class)).thenReturn(new DirectoryProvider[]{provider});
            when(searchFactory.getReaderProvider()).thenReturn(readerProvider);
            when(readerProvider.openReader(provider)).thenReturn(reader);

            nodeDocumentDAOStatic.when(NodeDocumentDAO::getInstance).thenReturn(nodeDocumentDAO);
            when(nodeDocumentDAO.getExtractedText(session, "doc-1")).thenReturn("");

            NodeResultSet result = SearchDAO.getInstance().moreLikeThis("doc-1", 5);

            assertNotNull(result);
        }
    }

    private void setSecuritySearchEvaluation(String value) throws Exception {
        Field field = Config.class.getDeclaredField("SECURITY_SEARCH_EVALUATION");
        field.setAccessible(true);
        field.set(null, value);
    }
}