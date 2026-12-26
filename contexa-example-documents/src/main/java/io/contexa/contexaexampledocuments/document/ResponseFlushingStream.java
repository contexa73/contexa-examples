package io.contexa.contexaexampledocuments.document;

import jakarta.servlet.http.HttpServletResponse;

import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.OutputStream;

/**
 * A streamed body whose flush reaches the client: Spring ignores the flush of a streaming body, so the response is
 * flushed instead. Contexa checks the decision at every write and flush of the response.
 */
final class ResponseFlushingStream extends FilterOutputStream {

    private final HttpServletResponse response;

    ResponseFlushingStream(OutputStream out, HttpServletResponse response) {
        super(out);
        this.response = response;
    }

    @Override
    public void write(byte[] bytes, int offset, int length) throws IOException {
        out.write(bytes, offset, length);
    }

    @Override
    public void flush() throws IOException {
        out.flush();
        response.flushBuffer();
    }
}
