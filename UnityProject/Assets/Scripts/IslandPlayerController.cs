using UnityEngine;

[RequireComponent(typeof(CharacterController))]
public sealed class IslandPlayerController : MonoBehaviour
{
    [SerializeField] private float moveSpeed = 5.2f;
    [SerializeField] private float lookSensitivity = 0.12f;
    [SerializeField] private float gravity = -22f;
    [SerializeField] private float jumpSpeed = 7f;

    private CharacterController controller;
    private Transform view;
    private float pitch;
    private float verticalVelocity;
    private Vector2 moveInput;
    private Vector2 lookInput;
    private bool jumpRequested;
    private bool lookHeld;

    private void Awake()
    {
        controller = GetComponent<CharacterController>();
        var cameraComponent = GetComponentInChildren<Camera>();
        if (cameraComponent == null)
        {
            var cameraObject = new GameObject("PlayerCamera");
            cameraObject.transform.SetParent(transform, false);
            cameraObject.transform.localPosition = new Vector3(0f, 1.55f, 0f);
            cameraComponent = cameraObject.AddComponent<Camera>();
        }
        view = cameraComponent.transform;
    }

    private void Update()
    {
        Vector2 keyboard = new Vector2(Input.GetAxisRaw("Horizontal"), Input.GetAxisRaw("Vertical"));
        Vector2 move = moveInput.sqrMagnitude > .01f ? moveInput : keyboard;
        move = Vector2.ClampMagnitude(move, 1f);

        if (Input.touchCount > 0)
        {
            for (int i = 0; i < Input.touchCount; i++)
            {
                Touch touch = Input.GetTouch(i);
                if (touch.position.x >= Screen.width * .42f && touch.phase == TouchPhase.Moved)
                    lookInput += touch.deltaPosition;
            }
        }
        else
        {
            if (Input.GetMouseButtonDown(0)) lookHeld = true;
            if (Input.GetMouseButtonUp(0)) lookHeld = false;
            if (lookHeld && Input.GetMouseButton(0))
                lookInput += new Vector2(Input.GetAxis("Mouse X"), Input.GetAxis("Mouse Y")) * 12f;
        }

        transform.Rotate(0f, lookInput.x * lookSensitivity, 0f);
        pitch = Mathf.Clamp(pitch - lookInput.y * lookSensitivity, -82f, 82f);
        view.localRotation = Quaternion.Euler(pitch, 0f, 0f);
        lookInput = Vector2.zero;

        if (controller.isGrounded && verticalVelocity < 0f)
            verticalVelocity = -2f;

        if (jumpRequested && controller.isGrounded)
            verticalVelocity = jumpSpeed;
        jumpRequested = false;

        verticalVelocity += gravity * Time.deltaTime;
        Vector3 direction = (transform.right * move.x + transform.forward * move.y).normalized;
        controller.Move((direction * moveSpeed + Vector3.up * verticalVelocity) * Time.deltaTime);
    }

    private void OnGUI()
    {
        float scale = Mathf.Clamp(Screen.width / 420f, .8f, 1.5f);
        GUI.matrix = Matrix4x4.TRS(Vector3.zero, Quaternion.identity, new Vector3(scale, scale, 1f));
        float w = Screen.width / scale;
        float h = Screen.height / scale;

        GUI.Label(new Rect(18f, 12f, 280f, 28f), "KOMARO ISLAND  |  EXPLORATION");
        GUI.Label(new Rect(18f, 38f, 280f, 24f), "Explore the island");

        float bx = 24f;
        float by = h - 174f;
        float s = 54f;
        if (GUI.RepeatButton(new Rect(bx + s, by, s, s), "▲")) moveInput.y = 1f;
        if (GUI.RepeatButton(new Rect(bx, by + s, s, s), "◀")) moveInput.x = -1f;
        if (GUI.RepeatButton(new Rect(bx + s, by + s, s, s), "▼")) moveInput.y = -1f;
        if (GUI.RepeatButton(new Rect(bx + s * 2f, by + s, s, s), "▶")) moveInput.x = 1f;
        if (GUI.Button(new Rect(w - 142f, h - 82f, 118f, 58f), "JUMP"))
            jumpRequested = true;

        GUI.Label(new Rect(w * .5f - 10f, h * .5f - 18f, 24f, 32f), "+");
        if (Event.current.type == EventType.Layout)
            moveInput = Vector2.zero;
    }
}
