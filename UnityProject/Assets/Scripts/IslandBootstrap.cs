using System.Collections.Generic;
using UnityEngine;
using UnityEngine.Rendering;

public sealed class IslandBootstrap : MonoBehaviour
{
    [Header("World")]
    [SerializeField] private int seed = 481516;
    [SerializeField, Range(64, 256)] private int terrainResolution = 160;
    [SerializeField] private float islandSize = 2300f;
    [SerializeField] private int treeCount = 900;
    [SerializeField] private int rockCount = 260;

    private void Start()
    {
        Random.InitState(seed);
        Application.targetFrameRate = 60;
        QualitySettings.vSyncCount = 0;
        BuildLighting();
        BuildIsland();
        BuildPlayer();
    }

    private float SampleHeight(float u, float v)
    {
        float r = Mathf.Sqrt(u * u + v * v);
        float edge = Mathf.Clamp01((1.02f - r) / .32f);
        float noise = Mathf.PerlinNoise((u + 4f) * 2.8f, (v + 4f) * 2.8f) * 18f
                    + Mathf.PerlinNoise((u + 8f) * 8f, (v + 8f) * 8f) * 5f;
        return Mathf.Max(-2f, edge * (18f + noise) - 5f);
    }

    private void BuildLighting()
    {
        RenderSettings.ambientMode = AmbientMode.Flat;
        RenderSettings.ambientLight = new Color(.48f, .52f, .55f);
        var sunObject = new GameObject("Sun");
        var sun = sunObject.AddComponent<Light>();
        sun.type = LightType.Directional;
        sun.intensity = 1.15f;
        sun.transform.rotation = Quaternion.Euler(48f, -32f, 0f);
        sun.shadows = LightShadows.Soft;
        RenderSettings.sun = sun;
    }

    private void BuildIsland()
    {
        var root = new GameObject("Island");
        var mesh = new Mesh { name = "Procedural island terrain" };
        mesh.indexFormat = IndexFormat.UInt32;

        int n = terrainResolution;
        var vertices = new Vector3[(n + 1) * (n + 1)];
        var colors = new Color[vertices.Length];
        var triangles = new int[n * n * 6];

        for (int z = 0; z <= n; z++)
        for (int x = 0; x <= n; x++)
        {
            float u = (float)x / n * 2f - 1f;
            float v = (float)z / n * 2f - 1f;
            float h = SampleHeight(u, v);
            int i = z * (n + 1) + x;
            vertices[i] = new Vector3(u * islandSize * .5f, h, v * islandSize * .5f);
            colors[i] = h < 2f ? new Color(.72f, .66f, .43f)
                      : h < 15f ? new Color(.25f, .38f, .2f)
                      : new Color(.34f, .36f, .34f);

            if (x < n && z < n)
            {
                int t = (z * n + x) * 6;
                triangles[t] = i;
                triangles[t + 1] = i + n + 1;
                triangles[t + 2] = i + 1;
                triangles[t + 3] = i + 1;
                triangles[t + 4] = i + n + 1;
                triangles[t + 5] = i + n + 2;
            }
        }

        mesh.vertices = vertices;
        mesh.triangles = triangles;
        mesh.colors = colors;
        mesh.RecalculateNormals();
        mesh.RecalculateBounds();

        var filter = root.AddComponent<MeshFilter>();
        filter.sharedMesh = mesh;
        var renderer = root.AddComponent<MeshRenderer>();
        renderer.sharedMaterial = MakeTerrainMaterial();
        root.AddComponent<MeshCollider>().sharedMesh = mesh;

        var water = GameObject.CreatePrimitive(PrimitiveType.Plane);
        water.name = "Ocean";
        water.transform.position = new Vector3(0f, -2.8f, 0f);
        water.transform.localScale = Vector3.one * 300f;
        water.GetComponent<Renderer>().sharedMaterial = MakeMaterial(new Color(.035f, .19f, .24f));
        var waterCollider = water.GetComponent<Collider>();
        if (waterCollider != null) Destroy(waterCollider);

        Scatter(root.transform, PrimitiveType.Cylinder, treeCount, true);
        Scatter(root.transform, PrimitiveType.Sphere, rockCount, false);
    }

    private void Scatter(Transform parent, PrimitiveType type, int count, bool trees)
    {
        var source = GameObject.CreatePrimitive(type);
        var sourceMesh = source.GetComponent<MeshFilter>().sharedMesh;
        Destroy(source);

        var combines = new List<CombineInstance>(count);
        int attempts = 0;
        while (combines.Count < count && attempts++ < count * 12)
        {
            float x = Random.Range(-islandSize * .47f, islandSize * .47f);
            float z = Random.Range(-islandSize * .47f, islandSize * .47f);
            float u = x / (islandSize * .5f);
            float v = z / (islandSize * .5f);
            if (u * u + v * v > .82f) continue;

            float y = SampleHeight(u, v);
            if (trees && y < 5f) continue;

            Vector3 scale = trees
                ? new Vector3(2.4f, Random.Range(5f, 9f), 2.4f)
                : Vector3.one * Random.Range(2f, 5f);
            float baseOffset = trees ? scale.y : scale.y * .45f;
            var matrix = Matrix4x4.TRS(
                new Vector3(x, y + baseOffset, z),
                Quaternion.Euler(0f, Random.Range(0f, 360f), 0f),
                scale);

            combines.Add(new CombineInstance { mesh = sourceMesh, transform = matrix });
        }

        if (combines.Count == 0) return;

        var combined = new Mesh
        {
            name = trees ? "Combined island trees" : "Combined island rocks",
            indexFormat = IndexFormat.UInt32
        };
        combined.CombineMeshes(combines.ToArray(), true, true);
        combined.RecalculateBounds();

        var holder = new GameObject(trees ? "Island Trees" : "Island Rocks");
        holder.transform.SetParent(parent, false);
        holder.AddComponent<MeshFilter>().sharedMesh = combined;
        holder.AddComponent<MeshRenderer>().sharedMaterial = MakeMaterial(
            trees ? new Color(.12f, .25f, .12f) : new Color(.32f, .33f, .32f));
    }

    private Material MakeTerrainMaterial()
    {
        var shader = Shader.Find("Universal Render Pipeline/Lit") ?? Shader.Find("Standard");
        var material = new Material(shader);
        material.color = Color.white;
        if (material.HasProperty("_BaseColor")) material.SetColor("_BaseColor", Color.white);
        return material;
    }

    private Material MakeMaterial(Color color)
    {
        var shader = Shader.Find("Universal Render Pipeline/Lit") ?? Shader.Find("Standard");
        var material = new Material(shader);
        material.color = color;
        if (material.HasProperty("_BaseColor")) material.SetColor("_BaseColor", color);
        return material;
    }

    private void BuildPlayer()
    {
        var player = new GameObject("Player");
        player.transform.position = new Vector3(0f, 55f, 0f);
        var controller = player.AddComponent<CharacterController>();
        controller.height = 1.8f;
        controller.radius = .35f;
        controller.center = new Vector3(0f, .9f, 0f);
        player.AddComponent<IslandPlayerController>();

        var cameraObject = new GameObject("PlayerCamera");
        cameraObject.transform.SetParent(player.transform, false);
        cameraObject.transform.localPosition = new Vector3(0f, 1.55f, 0f);
        cameraObject.AddComponent<Camera>().fieldOfView = 78f;
        cameraObject.AddComponent<AudioListener>();
    }
}
