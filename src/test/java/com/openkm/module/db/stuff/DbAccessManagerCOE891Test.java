package com.openkm.module.db.stuff;

import com.openkm.dao.bean.NodeBase;
import org.junit.Test;

import java.lang.reflect.Method;

import static org.junit.Assert.*;

public class DbAccessManagerCOE891Test {

    @Test
    public void targetType_shouldBeInterface() {
        assertTrue(DbAccessManager.class.isInterface());
    }

    @Test
    public void shouldDeclareCheckPermissionMethod() throws Exception {
        Method method = DbAccessManager.class.getMethod(
                "checkPermission",
                NodeBase.class,
                int.class
        );

        assertNotNull(method);
        assertEquals(void.class, method.getReturnType());
    }

    @Test
    public void shouldDeclareIsGrantedWithNodeAndPermissions() throws Exception {
        Method method = DbAccessManager.class.getMethod(
                "isGranted",
                NodeBase.class,
                int.class
        );

        assertNotNull(method);
        assertEquals(boolean.class, method.getReturnType());
    }

    @Test
    public void shouldDeclareIsGrantedWithNodeUserAndPermissions() throws Exception {
        Method method = DbAccessManager.class.getMethod(
                "isGranted",
                NodeBase.class,
                String.class,
                int.class
        );

        assertNotNull(method);
        assertEquals(boolean.class, method.getReturnType());
    }
}