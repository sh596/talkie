package com.windnsoft.smartwalkietalkie.shout;

import java.util.ArrayList;
import java.util.Iterator;

/**
 * Created by Windn(Windnsoft@gmail.com) on 2016.
 */


public class ClientPool {
    private ArrayList<SourceClient> clients = new ArrayList();

    public void addClient(SourceClient paramClient) {
        this.clients.add(paramClient);
    }

    public boolean connectAllClient(String paramString1, int paramInt, String paramString2, String paramString3, String paramString4) {
        boolean bool = true;
        Iterator localIterator = this.clients.iterator();
        for (; ; ) {
            if (!localIterator.hasNext()) {
                if (!bool) {
                    disconnectAllClients(true);
                }
                return bool;
            }
            SourceClient localClient = (SourceClient) localIterator.next();
            if ((!localClient.isConnected()) && (!localClient.connect(paramString1, paramInt, paramString2, paramString3, paramString4))) {
                bool = false;
            }
        }
    }

    public void disconnectAllClients(boolean paramBoolean) {
        Iterator localIterator = this.clients.iterator();
        for (; ; ) {
            if (!localIterator.hasNext()) {
                return;
            }
            ((SourceClient) localIterator.next()).disconnect(paramBoolean);
        }
    }

    public ArrayList<SourceClient> getClients() {
        return this.clients;
    }

    public void resetClients() {
        try {
            this.clients = new ArrayList();
            return;
        } finally {
//            localObject =finally;
//            throw ((Throwable) localObject);
        }
    }

    public void write(byte[] paramArrayOfByte, int paramInt) {
        Iterator localIterator = this.clients.iterator();
        for (; ; ) {
            if (!localIterator.hasNext()) {
                return;
            }
            ((SourceClient) localIterator.next()).write(paramArrayOfByte, paramInt);
        }
    }
}
