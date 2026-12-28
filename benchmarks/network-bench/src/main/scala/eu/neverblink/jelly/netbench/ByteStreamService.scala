package eu.neverblink.jelly.netbench

import io.grpc.{KnownLength, MethodDescriptor}
import org.apache.pekko.NotUsed
import org.apache.pekko.actor.ClassicActorSystemProvider
import org.apache.pekko.grpc.ProtobufSerializer
import org.apache.pekko.grpc.internal.BaseMarshaller
import org.apache.pekko.grpc.scaladsl.{GrpcExceptionHandler, GrpcMarshalling}
import org.apache.pekko.http.scaladsl.model.{HttpRequest, HttpResponse, StatusCodes}
import org.apache.pekko.stream.SystemMaterializer
import org.apache.pekko.stream.scaladsl.Source
import org.apache.pekko.util.ByteString

import java.io.{ByteArrayInputStream, InputStream}
import scala.concurrent.Future

/** A minimal gRPC service that streams byte arrays from the server to the client, for the formats
  * that have no gRPC service. It uses the same Pekko gRPC classes as RdfStreamService in Jelly, but
  * a gRPC message contains only the bytes.
  */
object ByteStreamService:
  private val name = "jelly.netbench.ByteStreamService"
  private val path = s"/$name/Subscribe"

  private object BytesSerializer extends ProtobufSerializer[Array[Byte]]:
    override def serialize(t: Array[Byte]): ByteString = ByteString.fromArrayUnsafe(t)
    override def deserialize(bytes: ByteString): Array[Byte] = bytes.toArrayUnsafe()
    override def deserialize(data: InputStream): Array[Byte] = data.readAllBytes()

  private object BytesMarshaller extends BaseMarshaller[Array[Byte]](BytesSerializer):
    override def stream(value: Array[Byte]): InputStream =
      new ByteArrayInputStream(value) with KnownLength

  val descriptor: MethodDescriptor[Array[Byte], Array[Byte]] =
    MethodDescriptor.newBuilder()
      .setType(MethodDescriptor.MethodType.SERVER_STREAMING)
      .setFullMethodName(MethodDescriptor.generateFullMethodName(name, "Subscribe"))
      .setRequestMarshaller(BytesMarshaller)
      .setResponseMarshaller(BytesMarshaller)
      .build()

  def handler(source: () => Source[Array[Byte], NotUsed])(using
      system: ClassicActorSystemProvider,
  ): HttpRequest => Future[HttpResponse] =
    val mat = SystemMaterializer(system).materializer
    import mat.executionContext
    val errors = GrpcExceptionHandler.defaultMapper
    request =>
      if request.uri.path.toString != path then
        Future.successful(HttpResponse(StatusCodes.NotFound))
      else
        GrpcMarshalling.negotiated(
          request,
          (reader, writer) =>
            GrpcMarshalling.unmarshal(request.entity)(using BytesSerializer, mat, reader)
              .map(_ =>
                GrpcMarshalling.marshalStream(source(), errors)(using
                  BytesSerializer,
                  writer,
                  system,
                ),
              ),
        ).getOrElse(Future.successful(HttpResponse(StatusCodes.UnsupportedMediaType)))
