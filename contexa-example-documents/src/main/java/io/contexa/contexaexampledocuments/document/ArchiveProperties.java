package io.contexa.contexaexampledocuments.document;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.util.unit.DataSize;

/**
 * The size of a ZIP and the speed it leaves at. A decision that blocks can cut only a response that is still being
 * sent, so the transfer has to last longer than the model takes to decide.
 */
@ConfigurationProperties("example.archive")
public record ArchiveProperties(@DefaultValue("48MB") DataSize size, @DefaultValue("2MB") DataSize bytesPerSecond) {
}
