package dev.panelume.reader;

import android.content.Context;

import java.io.IOException;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;

final class Fault extends IOException {
    private static final long serialVersionUID = 1L;
    final int message;
    final int httpStatus;
    private final transient Object[] args;

    Fault(int message,Object... args) {
        this(message,0,args);
    }

    private Fault(int message,int httpStatus,Object[] args) {
        this.message=message;
        this.httpStatus=httpStatus;
        this.args=args;
    }

    static Fault http(int status) {
        if(status==429) return new Fault(R.string.source_limit,status,new Object[0]);
        if(status==401 || status==403 || status==404 || status==451)
            return new Fault(R.string.access_required,status,new Object[0]);
        return new Fault(R.string.http_status,status,new Object[]{status});
    }

    static String describe(Context context, Throwable failure, int fallback) {
        if (failure instanceof Fault) {
            Fault fault = (Fault) failure;
            return context.getString(fault.message, fault.args);
        }
        if (failure instanceof SocketTimeoutException) return context.getString(R.string.timeout);
        if (failure instanceof UnknownHostException || failure instanceof ConnectException) {
            return context.getString(R.string.network_error);
        }
        return context.getString(fallback);
    }
}
