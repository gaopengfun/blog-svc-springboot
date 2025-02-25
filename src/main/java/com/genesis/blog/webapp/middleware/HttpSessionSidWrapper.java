package com.genesis.blog.webapp.middleware;

import javax.servlet.http.HttpSession;
import java.io.Serializable;
import java.util.Enumeration;

public class HttpSessionSidWrapper extends HttpSessionWrapper implements Serializable {

    private static final long serialVersionUID = 1L;
    private String sid = "";
    private String realSessionId = "";

    public HttpSessionSidWrapper() {
    }

    public HttpSessionSidWrapper(String sid, HttpSession session) {
        super(session);
        this.sid = sid;
        if (session != null) {
            this.realSessionId = session.getId();
        }

    }

    public Object getAttribute(String arg0) {
        return this.sid;
    }

    public Enumeration getAttributeNames() {
        return null;
    }

    public void invalidate() {
    }

    public void removeAttribute(String arg0) {
    }

    public void setAttribute(String arg0, Object arg1) {
    }

    public String getId() {
        return this.sid;
    }

    public String getRealSessionId() {
        return this.realSessionId;
    }

}
