const fs = require('node:fs');
const path = require('node:path');
const [backend, extractor, output] = process.argv.slice(2);
if (!backend || !extractor || !output) throw new Error('Expected backend, extractor and output directories');
function edit(file, before, after) {
  const source = fs.readFileSync(file, 'utf8');
  if (source.split(before).length !== 2) throw new Error(`Unexpected source context: ${file}`);
  fs.writeFileSync(file, source.replace(before, after));
}
edit(path.join(backend, 'build.gradle'),
  "com.github.FireMasterK:NewPipeExtractor:c83884eb5d2e9f077348acec3a2d9e9dc920ae91",
  "com.github.TeamNewPipe:NewPipeExtractor:v0.27.1");
edit(path.join(backend, 'build.gradle'),
  "com.github.FireMasterK:nanojson:a507525e549a836c3a8b6ab7090dca38e92942ef",
  "com.github.TeamNewPipe:nanojson:e9d656ddb49a412a5a0a5d5ef20ca7ef09549996");
const provider = path.join(backend, 'src/main/java/me/kavin/piped/utils/BgPoTokenProvider.java');
for (const client of ['WebEmbed', 'Android', 'Ios']) {
  edit(provider, `    @Override\n    public @Nullable PoTokenResult get${client}ClientPoToken(String videoId) {\n        return null;\n    }\n`, '');
}
for (const file of ['server/handlers/PlaylistHandlers.java', 'utils/CollectionUtils.java']) {
  const target = path.join(backend, 'src/main/java/me/kavin/piped', file);
  edit(target, 'info.getDescription().getContent()', 'info.getDescription().content()');
}
edit(path.join(backend, 'src/main/java/me/kavin/piped/utils/CollectionUtils.java'),
  'metaInfoItem.getContent().getContent()', 'metaInfoItem.getContent().content()');
const streamInfo = fs.readFileSync(path.join(extractor, 'extractor/src/main/java/org/schabi/newpipe/extractor/stream/StreamInfo.java'), 'utf8');
const before = 'throw new StreamExtractException(\n                    "Could not get any stream. See error variable to get further details.");';
if (streamInfo.split(before).length !== 2) throw new Error('Unexpected StreamInfo source');
fs.mkdirSync(output, {recursive: true});
fs.writeFileSync(path.join(output, 'StreamInfo.java'), streamInfo.replace(before, 'throw StreamExtractionDiagnostics.noStreams(streamInfo);'));

for (const file of [path.join(backend, 'src/main/java/me/kavin/piped/server/handlers/StreamHandlers.java')]) {
  const source = fs.readFileSync(file, 'utf8');
  if (source.split('Description::getContent').length !== 3) throw new Error('Unexpected comment accessors');
  fs.writeFileSync(file, source.replaceAll('Description::getContent', 'Description::content'));
}
const handler = fs.readFileSync(path.join(__dirname, '../piped-backend-diagnostics/backend/StreamHandlers.java'), 'utf8');
if (handler.split('Description::getContent').length !== 3) throw new Error('Unexpected diagnostic handler accessors');
fs.writeFileSync(path.join(output, 'StreamHandlers.java'), handler.replaceAll('Description::getContent', 'Description::content'));

// Both hostnames are official Maven Central endpoints. Keep plugin dependencies
// off the default hostname when shared CI runners are being rate limited.
edit(path.join(backend, 'build.gradle'), '    mavenCentral()', "    maven { url 'https://repo1.maven.org/maven2' }");
const settings = path.join(backend, 'settings.gradle');
const settingsSource = fs.readFileSync(settings, 'utf8');
if (settingsSource.includes('pluginManagement')) throw new Error('Unexpected plugin repositories');
fs.writeFileSync(settings, "pluginManagement { repositories { maven { url 'https://repo1.maven.org/maven2' }; gradlePluginPortal() } }\n" + settingsSource);
