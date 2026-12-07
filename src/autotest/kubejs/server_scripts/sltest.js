// Copied into run/kubejs/server_scripts/ by tools/run_client_test.sh. ServerChecks.kubejsChecks reads the result.
// KubeJS 6 has no data-driven recipe schemas, so only event.custom and event.remove are tested on 1.20.1.
ServerEvents.recipes(event => {
  event.custom({
    type: 'slowlight:ageing',
    ingredient: { item: 'minecraft:rotten_flesh' },
    result: { item: 'minecraft:leather' },
    days: 3
  }).id('sltest:kjs_custom')
  event.remove({ type: 'slowlight:ageing', output: 'minecraft:blue_dye' })
})
