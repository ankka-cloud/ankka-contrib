// ankka-contrib: integrations built on ankka's published SDK that are reusable but not the
// platform's. One module per integration, each published as `cloud.ankka:ankka-contrib-<name>_3`,
// and an image where an integration is deployable as it is. Released on its own cadence against a
// published ankka version (`ankkaVersion`); `sbt -Dankka.version=<v>` picks another, such as one
// just published locally from ankka's working tree with `sbt publishLocal`.

import Dependencies.*

ThisBuild / scalaVersion  := V.scala
ThisBuild / organization  := "cloud.ankka"
ThisBuild / versionScheme := Some("early-semver")

// ankka is published to its own Maven repository.
ThisBuild / resolvers += "ankka" at "https://maven.ankka.cloud"

ThisBuild / homepage := Some(url("https://github.com/ankka-cloud/ankka-contrib"))
ThisBuild / licenses := List("Apache-2.0" -> url("https://www.apache.org/licenses/LICENSE-2.0"))
ThisBuild / developers := List(
  Developer(
    "ankka-cloud",
    "Trevor Burton-McCreadie",
    "",
    url("https://github.com/ankka-cloud")
  )
)

// `-Dcontrib.release.local=<dir>` points `publishSigned` at a Maven-layout directory, which is what the
// release workflow publishes to maven.ankka.cloud, and how a release is rehearsed without publishing.
ThisBuild / publishTo := sys.props
  .get("contrib.release.local")
  .map(dir =>
    Resolver.file("local-release", file(dir))(Patterns(true, Resolver.mavenStyleBasePattern))
  )
  .orElse((ThisBuild / publishTo).value)

// Tests are serialised: suites that start containers contend when they overlap.
Global / concurrentRestrictions += Tags.limit(Tags.Test, 1)

lazy val commonSettings = Seq(
  scalacOptions ++= Seq("-deprecation", "-feature", "-Wunused:all", "-Werror", "-source:3.7"),
  javacOptions ++= Seq("--release", "21"),
  Test / fork              := true,
  Test / parallelExecution := false,
  // The Neo4j the store's suites start, never a literal tag in a test; a run may override it.
  Test / javaOptions += s"-Dankka.neo4j.image=${sys.props.getOrElse("ankka.neo4j.image", V.neo4jImage)}",
  libraryDependencies ++= Seq(munit % Test)
)

lazy val dockerSettings = Seq(
  dockerBaseImage    := "eclipse-temurin:21-jre",
  dockerUpdateLatest := true,
  dockerRepository   := sys.env.get("DOCKER_REPOSITORY"),
  dockerLabels ++= Map(
    "org.opencontainers.image.source"   -> "https://github.com/ankka-cloud/ankka-contrib",
    "org.opencontainers.image.licenses" -> "Apache-2.0",
    "org.opencontainers.image.title"    -> (Docker / packageName).value
  ),
  Docker / version := version.value.replace('+', '-')
)

/**
 * A `GraphStore` over Neo4j 5.26 or later: the merge statements, the version guard, placeholders
 * and tombstones.
 */
lazy val neo4jGraphStore = project
  .in(file("neo4j-graph-store"))
  .settings(commonSettings)
  .settings(
    name := "ankka-contrib-neo4j-graph-store",
    libraryDependencies ++= Seq(
      ankkaGraphSink,
      neo4jDriver,
      ankkaTestkit        % Test,
      testcontainersNeo4j % Test,
      testcontainersPg    % Test,
      logback             % Test
    )
  )

/**
 * The deployable sink: `ankka-graph-sink-neo4j`, a service registering one graph sink into Neo4j
 * from its environment.
 */
lazy val graphSinkNeo4j = project
  .in(file("graph-sink-neo4j"))
  .dependsOn(neo4jGraphStore)
  .enablePlugins(JavaAppPackaging, DockerPlugin)
  .settings(commonSettings)
  .settings(dockerSettings)
  .settings(
    name                := "ankka-graph-sink-neo4j",
    publish / skip      := true,
    Compile / mainClass := Some("ankka.contrib.graphsink.Main"),
    libraryDependencies ++= Seq(logback)
  )

lazy val root = project
  .in(file("."))
  .aggregate(neo4jGraphStore, graphSinkNeo4j)
  .settings(name := "ankka-contrib", publish / skip := true)
