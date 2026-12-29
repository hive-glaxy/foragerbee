ThisBuild / organization := "io.github.hive-glaxy"
ThisBuild / version      := "0.2.0"
ThisBuild / scalaVersion := "2.13.18"

// 仅在提供了 GITHUB_TOKEN 时启用发布与 GitHub Packages 解析（CI 自带，本地可缺省）
val hasGithubToken = sys.env.contains("GITHUB_TOKEN")
val publishSettings = if (hasGithubToken) Seq(
  ThisBuild / githubOwner      := "hive-glaxy",
  ThisBuild / githubRepository := "foragerbee"
) else Seq(credentials := Nil, githubSuppressPublicationWarning := true)

val hiveUtilsVersion = "0.2.0"
val queenVersion = "0.2.0"

lazy val root = (project in file("."))
  .settings(publishSettings)
  .settings(
    name := "foragerbee",
    Compile / run / fork := true,
    libraryDependencies ++= Seq(
      "org.chipsalliance" %% "chisel" % "7.13.0",
      "io.github.hive-glaxy" %% "hive-utils" % hiveUtilsVersion,
      "io.github.hive-glaxy" %% "queen" % queenVersion,
      "org.scalatest" %% "scalatest" % "3.2.19" % Test
    ),
    addCompilerPlugin("org.chipsalliance" % "chisel-plugin" % "7.13.0" cross CrossVersion.full),
    resolvers ++= (if (hasGithubToken) Seq(Resolver.githubPackages("hive-glaxy")) else Nil),
  )
