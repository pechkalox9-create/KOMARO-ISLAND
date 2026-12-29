using UnityEngine;
using UnityEngine.Rendering;

public sealed class IslandBootstrap : MonoBehaviour
{
    [Header("World")]
    [SerializeField] private int seed = 481516;
    [SerializeField] private int terrainResolution = 160;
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

    private void BuildLighting()
    {
        RenderSettings.ambientMode = AmbientMode.Flat;
        RenderSettings.ambientLight = new Color(.48f, .52f, .55f);
        var sun = new GameObject("Sun").AddComponent<Light>();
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
        mesh.indexFormat = UnityEngine.Rendering.IndexFormat.UInt32;
        int n = terrainResolution;
        var vertices = new Vector3[(n + 1) * (n + 1)];
        var colors = new Color[vertices.Length];
        var triangles = new int[n * n * 6];
        for (int z = 0; z <= n; z++)
        for (int x = 0; x <= n; x++)
        {
            float u = (float)x / n * 2f - 1f;
            float v = (float)z / n * 2f - 1f;
            float r = Mathf.Sqrt(u * u + v * v);
            float edge = Mathf.Clamp01((1.02f - r) / .32f);
            float noise = Mathf.PerlinNoise((u + 4f) * 2.8f, (v + 4f) * 2.8f) * 18f
                        + Mathf.PerlinNoise((u + 8f) * 8f, (v + 8f) * 8f) * 5f;
            float h = Mathf.Max(-2f, edge * (18f + noise) - 5f);
            int i = z * (n + 1) + x;
            vertices[i] = new Vector3(u * islandSize * .5f, h, v * islandSize * .5f);
            colors[i] = h < 2f ? new Color(.72f,.66f,.43f) : h < 15f ? new Color(.25f,.38f,.2f) : new Color(.34f,.36f,.34f);
            if (x < n && z < n)
            {
                int t = (z * n + x) * 6;
                triangles[t] = i; triangles[t+1] = i+n+1; triangles[t+2] = i+1;
                triangles[t+3] = i+1; triangles[t+4] = i+n+1; triangles[t+5] = i+n+2;
            }
        }
        mesh.vertices = vertices; mesh.triangles = triangles; mesh.colors = colors; mesh.RecalculateNormals();
        var mf = root.AddComponent<MeshFilter>(); mf.sharedMesh = mesh;
        var mr = root.AddComponent<MeshRenderer>();
        var mat = new Material(Shader.Find("Universal Render Pipeline/Lit") ?? Shader.Find("Standard"));
        mat.color = Color.white; mr.sharedMaterial = mat;
        root.AddComponent<MeshCollider>().sharedMesh = mesh;

        var water = GameObject.CreatePrimitive(PrimitiveType.Plane);
        water.name = "Ocean"; water.transform.position = new Vector3(0,-2.8f,0); water.transform.localScale = Vector3.one * 160f;
        water.GetComponent<Renderer>().sharedMaterial = MakeMaterial(new Color(.035f,.19f,.24f));
        Scatter(root.transform, PrimitiveType.Cylinder, treeCount, true);
        Scatter(root.transform, PrimitiveType.Sphere, rockCount, false);
    }

    private void Scatter(Transform parent, PrimitiveType type, int count, bool trees)
    {
        var holder = new GameObject(trees ? "Instanced trees" : "Rock fields");
        holder.transform.SetParent(parent, false);
        var mesh = GameObject.CreatePrimitive(type).GetComponent<MeshFilter>().sharedMesh;
        var material = MakeMaterial(trees ? new Color(.12f,.25f,.12f) : new Color(.32f,.33f,.32f));
        var combines = new System.Collections.Generic.List<CombineInstance>(count);
        int placed = 0, attempts = 0;
        while (placed < count && attempts++ < count * 8)
        {
            float x = Random.Range(-islandSize*.47f,islandSize*.47f);
            float z = Random.Range(-islandSize*.47f,islandSize*.47f);
            if (x*x+z*z > islandSize*islandSize*.205f) continue;
            float y = Mathf.PerlinNoise((x/islandSize+4f)*2.8f,(z/islandSize+4f)*2.8f)*18f;
            if (trees && y < 5f) continue;
            Vector3 scale = trees ? new Vector3(2.4f,Random.Range(5f,9f),2.4f) : Vector3.one*Random.Range(2f,5f);
            var transformMatrix = Matrix4x4.TRS(new Vector3(x,y,z),Quaternion.Euler(0,Random.Range(0,360),0),scale);\n            combines.Add(new CombineInstance { mesh = mesh, transform = transformMatrix });\n            placed++;
        }
        for (int i=0;i<placed;i+=1023)
        {
            int amount = Mathf.Min(1023,placed-i);
            var batch = new Matrix4x4[amount]; System.Array.Copy(matrices,i,batch,0,amount);
            Graphics.DrawMeshInstanced(mesh,0,material,batch,amount);
        }
    }

    private Material MakeMaterial(Color color)
    {
        var m = new Material(Shader.Find("Universal Render Pipeline/Lit") ?? Shader.Find("Standard"));
        m.color = color; return m;
    }

    private void BuildPlayer()
    {
        var player = new GameObject("Player");
        player.transform.position = new Vector3(0, 28, 0);
        player.AddComponent<CharacterController>();
        player.AddComponent<IslandPlayerController>();
        var cameraObject = new GameObject("PlayerCamera");
        cameraObject.transform.SetParent(player.transform);
        cameraObject.transform.localPosition = new Vector3(0,1.55f,0);
        cameraObject.AddComponent<Camera>().fieldOfView = 78f;
        cameraObject.AddComponent<AudioListener>();
    }
}
