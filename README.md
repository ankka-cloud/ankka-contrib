# ankka-contrib

Integrations built on [ankka](https://github.com/ankka-cloud/ankka)'s published SDK that
are reusable but not the platform's: one module per integration, released on its own cadence
against a published ankka version.

| Module | Artifact | What it is |
|---|---|---|
| `neo4j-graph-store` | `cloud.ankka:ankka-contrib-neo4j-graph-store_3` | A `GraphStore` over Neo4j 5.26 or later for ankka's graph sink: the merge statements, the version guard, placeholder endpoints and tombstones, with the password kept out of every message. |
| `graph-sink-neo4j` | image `ghcr.io/ankka-cloud/ankka-graph-sink-neo4j` | The deployable sink: a service registering one graph sink into Neo4j from its environment, deployed into a project like any service. |

## The graph sink into Neo4j

ankka's graph sink (`ankka-graph-sink`, in ankka) reads a delta topic and applies each delta to a
`GraphStore`; the rules are the platform's, documented at
[docs.ankka.cloud/deploy/graph-sink](https://docs.ankka.cloud/deploy/graph-sink/). This repository
holds the Neo4j store and a ready image.

In a service of your own, with the library from `https://maven.ankka.cloud`:

```scala
resolvers += "ankka" at "https://maven.ankka.cloud"
libraryDependencies += "cloud.ankka" %% "ankka-contrib-neo4j-graph-store" % "<version>"
```

```scala
import ankka.contrib.neo4j.{Neo4jSettings, Neo4jStore}
import ankka.graph.sink.GraphSink

val store = Neo4jStore(Neo4jSettings(uri, username, password))
Ankka.service.register(GraphSink("cart-graph", store, version = 1).descriptor)
```

As the image, in a project:

```bash
ankka projects topics set cart-graph --partitions 3 --compacted -p checkout
ankka projects secrets set graph-store username=neo4j password=- -p checkout
ankka services apply -f cart-graph-sink.json -p checkout
```

with a descriptor naming the image and its variables: `ANKKA_GRAPH_SINK_TOPIC` (required),
`ANKKA_GRAPH_SINK_VERSION` (1; raise it to build the store again from the topic),
`ANKKA_GRAPH_SINK_PARALLEL` (true), `NEO4J_URI`, `NEO4J_USERNAME`, `NEO4J_PASSWORD` (required),
`NEO4J_DATABASE` (neo4j), `ANKKA_GRAPH_SINK_TRANSACTION_TIMEOUT` (30s), and `"database": "none"`,
since the sink keeps no state of its own.

## Building

Docker is required: the store's suites start Neo4j and Postgres in containers.

```bash
sbt test                                   # against the ankka version in project/Dependencies.scala
sbt -Dankka.version=0.21.0+5-abc-SNAPSHOT test   # against one just published locally from ankka (`sbt publishLocal` there)
sbt graphSinkNeo4j/docker:publishLocal     # the image, ankka-graph-sink-neo4j:<version>
```

The fixtures the store is proven against (`neo4j-graph-store/src/test/resources/graph-deltas/`) are
copies of ankka's `protocol/fixtures/graph-deltas/` at the version the build names; copy them again
when the version moves.

## Releasing

A tag `v*` publishes the libraries to `https://maven.ankka.cloud`, beside ankka's own, and the image to
GitHub Container Registry. The libraries are signed with the organisation's `PGP_SECRET` and
`PGP_PASSPHRASE`, and pushed by the `ankka-release` GitHub App; `gh workflow run release-access` checks
that both are in place. The first push of the image fails at the public-pull check until the package is
made public once in its settings.

Apache-2.0, as ankka.
