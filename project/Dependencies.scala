import sbt.*

object Dependencies {

  object V {
    val scala = "3.9.0"

    /**
     * The ankka this release builds against. `-Dankka.version=<v>` overrides it, for a locally
     * published one.
     */
    val ankka = sys.props.getOrElse("ankka.version", "0.21.0")

    val neo4jDriver    = "5.28.5"
    val neo4jImage     = "neo4j:5.26-community"
    val testcontainers = "2.0.5"
    val logback        = "1.6.8"
    val munit          = "1.3.6"
  }

  val ankkaGraphSink = "cloud.ankka" %% "ankka-graph-sink" % V.ankka
  val ankkaTestkit   = "cloud.ankka" %% "ankka-testkit"    % V.ankka

  val neo4jDriver         = "org.neo4j.driver"   % "neo4j-java-driver"         % V.neo4jDriver
  val testcontainersNeo4j = "org.testcontainers" % "testcontainers-neo4j"      % V.testcontainers
  val testcontainersPg    = "org.testcontainers" % "testcontainers-postgresql" % V.testcontainers
  val logback             = "ch.qos.logback"     % "logback-classic"           % V.logback
  val munit               = "org.scalameta"     %% "munit"                     % V.munit
}
