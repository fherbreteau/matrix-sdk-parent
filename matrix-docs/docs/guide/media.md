# Media

`client.mediaManagement()` uploads and downloads the files of the [content repository](https://spec.matrix.org/v1.19/client-server-api/#content-repository). An uploaded file is identified by an `mxc://<server name>/<media id>` URI.

## Small files

`upload(byte[], ...)`, `download(...)` and `thumbnail(...)` hold the whole file in memory.

```java
MediaManagement media = client.mediaManagement();
URI mxc = media.upload(bytes, "image/png", "logo.png");
byte[] downloaded = media.download(mxc.getAuthority(), mxc.getPath().substring(1), null).binaryBody();
```

## Large files

Stream large files to keep the memory use bounded. The configured transport must support streaming, as `JdkHttpTransport`, `OkHttpTransport` and `Apache5HttpTransport` do; otherwise these methods throw `UnsupportedStreamingMatrixException` without sending anything.

### Upload

Give the length of the content: some homeservers, such as Synapse, refuse an upload without it. The SDK reads the stream once and does not close it.

```java
URI mxc;
try (InputStream content = Files.newInputStream(file)) {
    mxc = media.upload(content, Files.size(file), "video/mp4", file.getFileName().toString());
}
```

`upload(serverName, mediaId, content, ...)` sends the content to a URI reserved with `createContent()`.

### Download and thumbnail

`downloadStream` and `thumbnailStream` return a `MediaDownload`, which you must close: it holds a connection. Closing it before the end abandons the transfer.

```java
try (MediaDownload download = media.downloadStream(mxc.getAuthority(), mxc.getPath().substring(1), null,
        Duration.ofSeconds(30))) {
    Files.copy(download.content(), target);
}
```

The last argument is how long the homeserver may wait for a file which is reserved but not uploaded yet (`timeout_ms`), or `null`. When the wait ends, a `ResponseMatrixException` with the code `M_NOT_YET_UPLOADED` is thrown. The timeouts of your transport still apply, so keep it shorter than them.

## Limitations

- A streaming request is not sent again after a rate limit, whatever the [retry policy](errors.md).
- An upload cannot be replayed when the access token has expired: the SDK refreshes the token and throws the error, so open the file again and retry.
