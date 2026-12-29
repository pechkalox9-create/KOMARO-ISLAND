using UnityEngine;

[RequireComponent(typeof(CharacterController))]
public sealed class IslandPlayerController : MonoBehaviour
{
    [SerializeField] private float moveSpeed = 5.2f;
    [SerializeField] private float lookSensitivity = 2.2f;
    [SerializeField] private float gravity = -22f;
    private CharacterController controller;
    private Transform view;
    private float pitch, verticalVelocity;
    private Vector2 moveInput, lookInput;
    private bool lookHeld;

    private void Awake()
    {
        controller = GetComponent<CharacterController>();
        view = GetComponentInChildren<Camera>().transform;
        Cursor.lockState = CursorLockMode.Locked;
    }

    private void Update()
    {
        if (Input.GetKeyDown(KeyCode.Escape)) Cursor.lockState = CursorLockMode.None;
        if (Input.GetMouseButtonDown(0)) Cursor.lockState = CursorLockMode.Locked;
        Vector2 keyboard = new Vector2(Input.GetAxisRaw("Horizontal"),Input.GetAxisRaw("Vertical"));
        Vector2 move = moveInput.sqrMagnitude > .01f ? moveInput : keyboard;
        Vector2 look = lookInput;
        if (Input.touchCount == 0) look += new Vector2(Input.GetAxis("Mouse X"),Input.GetAxis("Mouse Y"));
        transform.Rotate(0,look.x*lookSensitivity,0);
        pitch = Mathf.Clamp(pitch-look.y*lookSensitivity,-82f,82f);
        view.localRotation = Quaternion.Euler(pitch,0,0);
        if (controller.isGrounded && verticalVelocity < 0) verticalVelocity = -2f;
        verticalVelocity += gravity*Time.deltaTime;
        Vector3 direction = (transform.right*move.x + transform.forward*move.y).normalized;
        controller.Move((direction*moveSpeed+Vector3.up*verticalVelocity)*Time.deltaTime);
        lookInput = Vector2.zero;
    }

    private void OnGUI()
    {
        const float size=58f;
        GUI.Label(new Rect(Screen.width*.5f-8,Screen.height*.5f-12,20,24),"+");
        GUI.Label(new Rect(18,12,240,28),"KOMARO ISLAND  |  EXPLORATION");
        GUI.Label(new Rect(18,38,280,24),"WASD / left stick: move • right side: look");
        if (GUI.Button(new Rect(Screen.width-150,Screen.height-90,125,58),"JUMP") && controller.isGrounded) verticalVelocity=7f;
        if (GUI.Button(new Rect(18,Screen.height-100,150,68),"MOVE ▲")) moveInput=Vector2.up;
        if (GUI.Button(new Rect(18,Screen.height-28,150,24),"STOP")) moveInput=Vector2.zero;
        if (Event.current.type==EventType.MouseDown && Event.current.mousePosition.x>Screen.width*.35f) lookHeld=true;
        if (Event.current.type==EventType.MouseUp) lookHeld=false;
        if (Event.current.type==EventType.MouseDrag && lookHeld) lookInput+=Event.current.delta;
    }
}
