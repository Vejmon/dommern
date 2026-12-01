FROM eclipse-temurin:21-jre

# libusb-1.0-0 and libstdc++6 are required by picotool
# alsa-utils and libsaound2t64 help with sound support
RUN apt-get update && apt-get install -y --no-install-recommends \
        curl ca-certificates libusb-1.0-0 libstdc++6 alsa-utils libasound2t64 && \
    curl -fsSL https://github.com/raspberrypi/pico-sdk-tools/releases/download/v2.3.1-0/picotool-2.3.1-x86_64-lin.tar.gz | tar -xz -C /opt && \
    rm -rf /var/lib/apt/lists/* && \
    ln -s /opt/picotool/picotool /usr/local/bin/picotool
RUN picotool help

RUN mkdir pico
WORKDIR /pico
RUN curl -LO https://github.com/Vejmon/lanesniffer/releases/latest/download/lanesniffer.uf2
WORKDIR /
EXPOSE 8080
COPY build/libs/*.jar app.jar

ENTRYPOINT ["java", "-jar", "app.jar"]