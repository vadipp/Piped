FROM 1337kavin/piped@sha256:7747e19ee501c0a3afa94dd3d6e982dd4247f1babe03fb515b4a0f0b87f82b2e
ARG SOURCE_REVISION
LABEL org.opencontainers.image.revision=$SOURCE_REVISION
COPY piped.jar /app/piped.jar
COPY tests/ExtractorProbe.class /opt/extractor-probe/ExtractorProbe.class
COPY provenance.json /opt/extractor-probe/provenance.json
